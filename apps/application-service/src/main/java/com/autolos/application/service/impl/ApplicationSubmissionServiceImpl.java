package com.autolos.application.service.impl;

import com.autolos.application.constants.ApplicationConstants;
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
import com.autolos.contracts.enums.FraudDisposition;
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
import java.util.Objects;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationSubmissionServiceImpl implements ApplicationSubmissionService {

    private static final List<ApplicationStatus> ACTIVE_STATUSES = List.copyOf(EnumSet.of(
        ApplicationStatus.DRAFT
    ));

    private final ApplicationMapper mapper;
    private final ApplicationRepository repository;
    private final EventPublisher eventPublisher;
    private final SubmissionReadinessValidator submissionReadinessValidator;
    private final ApplicationFraudService fraudService;

    @Override
    public ApplicationResponse submit(String applicationId, String idempotencyKey) {

        log.info("[APPLICATION SUBMISSION] Received request to submit applicationId={} (Idempotency key={})",
            applicationId, idempotencyKey);

        if(idempotencyKey == null || idempotencyKey.isBlank()) {
            log.warn("[APPLICATION SUBMISSION] No idempotencyKey found in the request. Aborting the submission...");
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "No Idempotency Key has been provided for the given request."
            );
        }

        Optional<ApplicationDocument> searchedApplication = repository.findById(applicationId);
        if(searchedApplication.isEmpty()) {
            log.warn("[APPLICATION SUBMISSION] No application found with applicationId={}", applicationId);
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No application has been found with applicationId=" + applicationId
            );
        }
        ApplicationDocument application = searchedApplication.get();

        if(Objects.equals(application.getSubmissionIdempotencyKey(), idempotencyKey)) {
            log.warn("[APPLICATION SUBMISSION] The same idempotency key is used to submit again. Returning current application status...");
            return mapper.toResponse(application);
        }
        application.setSubmissionIdempotencyKey(idempotencyKey);

        if(application.getStatus() == ApplicationStatus.DRAFT) {

            // Submission validator must be applied
            List<String> validationErrors = submissionReadinessValidator.validate(application);
            if (!validationErrors.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Application failed pre-submission checks: " + String.join("; ", validationErrors));
            }

            // Now we will check if any application has the car loan
            String taxIdentifier = application.getPrimaryApplicant().getTaxIdentifier();
            String vin = application.getVehicleDetails().getVin();
            String dealerId = application.getDealerDetails().getDealerId();
            String currentApplicationId = application.getId();
            if (taxIdentifier != null && vin != null && dealerId != null) {
                repository.findFirstByPrimaryApplicantTaxIdentifierAndVehicleDetailsVinAndDealerDetailsDealerIdAndStatusNotIn(
                        taxIdentifier, vin, dealerId, ACTIVE_STATUSES)
                    .filter(existing -> !existing.getId().equals(currentApplicationId))
                    .ifPresent(existing -> {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "An active application already exists for this applicant and vehicle: " + existing.getId());
                    });
            }

            // Safe-guard to enforce the constraints
            application.setStatusBeforeFraudHold(ApplicationStatus.SUBMITTED);
            application.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
            application.setFraudHoldActive(true);
            application.setFraudStatus(ApplicationConstants.FRAUD_AUTOMATIC_PENDING_STATUS);
            application.setSubmissionEventDispatched(false);
            application.setUpdatedAt(Instant.now());

            application = repository.save(application);

            log.info("[APPLICATION SUBMISSION] Evaluating draft for fraud review before submission...");
            application = fraudService.evaluateSubmission(application);

            log.info("[APPLICATION SUBMISSION] Successfully received fraud review results for applicationId={}. Result = {}.",
                application.getId(),
                application.getFraudStatus());

            if(!application.isFraudHoldActive()) {
                application = dispatchSubmission(application);
                log.info("[APPLICATION SUBMISSION] No fraud detected, so auto-submitting the application (applicationId={})",applicationId);
            } else {
                log.warn("[APPLICATION SUBMISSION] Fraud detected by system, so putting the status on HOLD!");
            }
            return mapper.toResponse(application);

        } else if(application.getStatus() == ApplicationStatus.UNDER_FRAUD_REVIEW) {
            if(!application.isFraudHoldActive()) {
                log.info("[APPLICATION SUBMISSION] Fraud detection resolved so auto-submitting the application (applicationId={})",applicationId);
                application = dispatchSubmission(application);
            } else {
                log.warn("[APPLICATION SUBMISSION] Fraud hold guard is still in place. Current fraud status={}", application.getFraudStatus());
                if(Objects.equals(application.getFraudStatus(), FraudDisposition.CONFIRMED_FRAUD.name())) {
                    log.warn("[APPLICATION SUBMISSION] Confirmed fraud status, so cancelling the application.");
                    application.setStatus(ApplicationStatus.CANCELLED);
                } else {
                    log.info("[APPLICATION SUBMISSION] Please review and decide on fraud status, as fraud hold is still active.");
                }
            }
            return mapper.toResponse(application);
        } else {
            log.warn("[APPLICATION SUBMISSION] Cannot submit an application with the following status: {} (applicationId={})",
                application.getStatus(), applicationId);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Application not in DRAFT/FRAUD_REVIEW stage");
        }
    }

    @Override
    public void resumeSubmission(String applicationId) {
        log.info("[APPLICATION SUBMISSION] Resuming application submission with applicationId={}", applicationId);
        ApplicationDocument app = repository.findById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found: " + applicationId));
        if (!app.isSubmissionEventDispatched() && app.getStatus() == ApplicationStatus.SUBMITTED) {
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
