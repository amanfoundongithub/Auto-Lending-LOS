package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationSubmissionService;
import com.autolos.application.service.ApplicationFraudService;
import com.autolos.application.service.FraudHoldGuard;
import com.autolos.application.validator.SubmissionReadinessValidator;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import com.autolos.security.UserContext;
import com.autolos.security.UserContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationSubmissionServiceImpl implements ApplicationSubmissionService {

    private static final List<ApplicationStatus> ACTIVE_STATUSES = List.copyOf(EnumSet.of(
        ApplicationStatus.SUBMITTED,
        ApplicationStatus.IN_REVIEW,
        ApplicationStatus.UNDER_FRAUD_REVIEW,
        ApplicationStatus.PENDING_MANUAL_REVIEW,
        ApplicationStatus.DECIDED_APPROVED,
        ApplicationStatus.DECIDED_CONDITIONALLY_APPROVED,
        ApplicationStatus.DECIDED_COUNTER_OFFER,
        ApplicationStatus.COUNTER_OFFER_ACCEPTED,
        ApplicationStatus.STIPULATIONS_PENDING,
        ApplicationStatus.STIPULATIONS_CLEARED,
        ApplicationStatus.CONTRACT_GENERATED,
        ApplicationStatus.PARTIALLY_SIGNED,
        ApplicationStatus.CONTRACT_SIGNED,
        ApplicationStatus.FUNDING_PENDING,
        ApplicationStatus.FUNDED));

    private final ApplicationMapper mapper;
    private final ApplicationRepository repository;
    private final EventPublisher eventPublisher;
    private final SubmissionReadinessValidator submissionReadinessValidator;
    private final ApplicationFraudService fraudService;

    @Override
    public ApplicationResponse submit(String applicationId, String idempotencyKey) {
        log.info("[APPLICATION_SUBMIT] Received request to submit applicationId={}", applicationId);
        ApplicationDocument application = repository.findById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Application not found: " + applicationId));

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            if ("PENDING_AUTO".equals(application.getFraudStatus())
                && java.util.Objects.equals(idempotencyKey, application.getSubmissionIdempotencyKey())) {
                application = fraudService.evaluateSubmission(application);
                if (!application.isFraudHoldActive()) {
                    application = dispatchSubmission(application);
                }
                return mapper.toResponse(application);
            }
            if (idempotencyKey != null && idempotencyKey.equals(application.getSubmissionIdempotencyKey())) {
                log.info("[APPLICATION_SUBMIT] Idempotent retry for applicationId={}", applicationId);
                if (!application.isFraudHoldActive() && !application.isSubmissionEventDispatched()) {
                    application = dispatchSubmission(application);
                }
                return mapper.toResponse(application);
            }
            FraudHoldGuard.requireNoHold(application);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Application " + applicationId + " cannot be submitted from state " + application.getStatus());
        }

        FraudHoldGuard.requireNoHold(application);
        List<String> validationErrors = submissionReadinessValidator.validate(application);
        if (!validationErrors.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Application failed pre-submission checks: " + String.join("; ", validationErrors));
        }

        String taxIdentifier = application.getPrimaryApplicant().getTaxIdentifier();
        String vin = application.getVehicleDetails().getVin();
        String dealerId = application.getDealerDetails().getDealerId();
        String currentApplicationId = application.getId();
        if (taxIdentifier != null && vin != null && dealerId != null) {
            repository.findFirstByPrimaryApplicantTaxIdentifierAndVehicleDetailsVinAndDealerDetailsDealerIdAndStatusIn(
                    taxIdentifier, vin, dealerId, ACTIVE_STATUSES)
                .filter(existing -> !existing.getId().equals(currentApplicationId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "An active application already exists for this applicant and vehicle: " + existing.getId());
                });
        }

        UserContext user = UserContextHolder.get();
        Instant now = Instant.now();
        application.setSubmittedByUserId(user == null ? "SYSTEM" : user.userId());
        application.setSubmissionIdempotencyKey(idempotencyKey);
        application.setSubmittedAt(now);
        application.setExpiresAt(now.plus(30, ChronoUnit.DAYS));
        application.setStatusBeforeFraudHold(ApplicationStatus.SUBMITTED);
        application.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        application.setFraudHoldActive(true);
        application.setFraudStatus("PENDING_AUTO");
        application.setSubmissionEventDispatched(false);
        application.setUpdatedAt(now);

        application = repository.save(application);
        application = fraudService.evaluateSubmission(application);
        if (!application.isFraudHoldActive()) {
            application = dispatchSubmission(application);
        }

        log.info("[APPLICATION_SUBMIT] Successfully submitted applicationId={}", applicationId);
        return mapper.toResponse(application);
    }

    @Override
    public void resumeSubmission(String applicationId) {
        ApplicationDocument app = repository.findById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found: " + applicationId));
        if (!app.isSubmissionEventDispatched() && app.getSubmittedAt() != null
            && app.getStatus() == ApplicationStatus.SUBMITTED) {
            FraudHoldGuard.requireNoHold(app);
            dispatchSubmission(app);
        }
    }

    private ApplicationDocument dispatchSubmission(ApplicationDocument app) {
        FraudHoldGuard.requireNoHold(app);
        publishSubmissionEvent(app);
        app.setSubmissionEventDispatched(true);
        app.setUpdatedAt(Instant.now());
        return repository.save(app);
    }

    private void publishSubmissionEvent(ApplicationDocument application) {
        DealerOptionDetails selectedOption = application.getDealerOptions().stream()
            .filter(DealerOptionDetails::isSelected)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No selected deal scenario for " + application.getId()));
        ApplicationSubmittedPayload payload = mapper.toSubmittedPayload(application, selectedOption);
        DomainEvent<ApplicationSubmittedPayload> event = DomainEvent.of(
            ApplicationEvents.APPLICATION_SUBMITTED_EVENT,
            application.getId(),
            MDC.get(CorrelationIdFilter.MDC_KEY),
            payload);
        eventPublisher.publish(event);
    }
}
