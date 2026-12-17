package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationFraudService;
import com.autolos.application.service.FraudReviewClient;
import com.autolos.contracts.dto.FraudAssessmentResponse;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationFraudServiceImpl implements ApplicationFraudService {

    private final ApplicationRepository repository;
    private final FraudReviewClient fraudClient;
    private final ApplicationMapper mapper;
    private final EventPublisher eventPublisher;

    @Override
    public ApplicationDocument evaluateSubmission(ApplicationDocument app) {
        return completeAssessment(app, false);
    }

    @Override
    public ApplicationResponse requestReview(String applicationId) {
        ApplicationDocument app = findByIdOrThrow(applicationId);
        if (app.isFraudHoldActive()) {
            if ("PENDING_MANUAL".equals(app.getFraudStatus())) {
                return mapper.toResponse(completeAssessment(app, true));
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fraud hold is already active");
        }
        if (EnumSet.of(ApplicationStatus.DRAFT, ApplicationStatus.FUNDING_PENDING, ApplicationStatus.FUNDED,
            ApplicationStatus.DECIDED_DECLINED, ApplicationStatus.CANCELLED, ApplicationStatus.EXPIRED)
            .contains(app.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Fraud review cannot be requested from state " + app.getStatus());
        }
        app.setStatusBeforeFraudHold(app.getStatus());
        app.setFraudHoldActive(true);
        app.setFraudStatus("PENDING_MANUAL");
        app.setFraudCaseId(null);
        app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        app.setUpdatedAt(Instant.now());
        return mapper.toResponse(completeAssessment(repository.save(app), true));
    }

    private ApplicationDocument completeAssessment(ApplicationDocument app, boolean manual) {
        FraudAssessmentResponse assessment = fraudClient.evaluate(app, manual);
        if (assessment.disposition() == null
            || (assessment.fundingBlocked() && assessment.disposition() != FraudDisposition.INVESTIGATING)
            || (!assessment.fundingBlocked() && assessment.disposition() != FraudDisposition.CLEAR)) {
            throw new IllegalStateException("Inconsistent fraud assessment for " + app.getId());
        }
        if (assessment.fundingBlocked() && (assessment.caseId() == null || assessment.caseId().isBlank())) {
            throw new IllegalStateException("Blocked fraud assessment has no case ID for " + app.getId());
        }
        if (manual && !assessment.fundingBlocked()) {
            throw new IllegalStateException("Manual fraud review did not create a hold for " + app.getId());
        }
        app.setFraudCaseId(assessment.caseId());
        app.setFraudScore(assessment.fraudScore());
        app.setFraudStatus(assessment.disposition().name());
        app.setFraudHoldActive(assessment.fundingBlocked());
        if (!assessment.fundingBlocked()) {
            app.setStatus(app.getStatusBeforeFraudHold());
            app.setStatusBeforeFraudHold(null);
        }
        app.setUpdatedAt(Instant.now());
        return repository.save(app);
    }

    @Override
    public void applyFraudHold(String applicationId, String caseId, int fraudScore) {
        ApplicationDocument app = findByIdOrThrow(applicationId);
        if (app.isFraudHoldActive()) {
            return;
        }
        app.setFraudHoldActive(true);
        app.setFraudCaseId(caseId);
        app.setFraudScore(fraudScore);
        app.setFraudStatus("INVESTIGATING");
        if (app.getStatus() != ApplicationStatus.DECIDED_DECLINED && app.getStatus() != ApplicationStatus.FUNDED) {
            app.setStatusBeforeFraudHold(app.getStatus());
            app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        }
        app.setUpdatedAt(Instant.now());
        repository.save(app);
    }

    @Override
    public void clearFraudHold(String applicationId, String caseId) {
        ApplicationDocument app = findByIdOrThrow(applicationId);
        if (app.getFraudCaseId() != null && !app.getFraudCaseId().equals(caseId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fraud case does not match active hold");
        }
        app.setFraudHoldActive(false);
        app.setFraudCaseId(caseId);
        app.setFraudStatus("FALSE_POSITIVE");
        if (app.getStatus() == ApplicationStatus.UNDER_FRAUD_REVIEW) {
            if (app.getStatusBeforeFraudHold() == null) {
                log.warn("Missing pre-fraud status for legacy application {}; restoring IN_REVIEW", applicationId);
                app.setStatus(ApplicationStatus.IN_REVIEW);
            } else {
                app.setStatus(app.getStatusBeforeFraudHold());
            }
            app.setStatusBeforeFraudHold(null);
        }
        app.setUpdatedAt(Instant.now());
        repository.save(app);
    }

    @Override
    public void declineForConfirmedFraud(String applicationId, String caseId) {
        ApplicationDocument app = findByIdOrThrow(applicationId);
        if (app.getFraudCaseId() != null && !app.getFraudCaseId().equals(caseId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fraud case does not match active hold");
        }
        app.setFraudHoldActive(true);
        app.setFraudCaseId(caseId);
        boolean alreadyConfirmed = "CONFIRMED_FRAUD".equals(app.getFraudStatus());
        app.setFraudStatus("CONFIRMED_FRAUD");
        if (app.getStatus() != ApplicationStatus.FUNDED) {
            if (!alreadyConfirmed && app.getStatus() != ApplicationStatus.DECIDED_DECLINED
                && app.getStatusBeforeFraudHold() != ApplicationStatus.DECIDED_DECLINED) {
                app.setFraudDeclinedAt(Instant.now());
            }
            app.setStatus(ApplicationStatus.DECIDED_DECLINED);
        }
        app.setStatusBeforeFraudHold(null);
        app.setPendingFraudDecision(null);
        app.setPendingFraudContractId(null);
        app.setPendingFraudContractDocumentId(null);
        app.setUpdatedAt(Instant.now());
        app = repository.save(app);
        if (app.getStatus() == ApplicationStatus.DECIDED_DECLINED && app.getFraudDeclinedAt() != null) {
            publishFraudDecline(app, caseId);
        }
    }

    private void publishFraudDecline(ApplicationDocument app, String caseId) {
        ApplicantDto primary = mapper.toApplicantDto(app.getPrimaryApplicant());
        if (primary == null) {
            throw new IllegalStateException("Cannot generate fraud decline notice without primary applicant: " + app.getId());
        }
        List<ApplicantDto> coApplicants = app.getCoApplicants() == null ? List.of()
            : app.getCoApplicants().stream().map(mapper::toApplicantDto).toList();
        ApplicationDeclinedPayload payload = new ApplicationDeclinedPayload(
            app.getId(), app.getDealerId(), app.getCustomerId(), primary,
            coApplicants.isEmpty() ? null : coApplicants.getFirst(), null, null, null,
            List.of("Confirmed fraud in the application"), app.getFraudDeclinedAt(), coApplicants, List.of());
        String eventId = UUID.nameUUIDFromBytes(
            ("fraud-decline:" + app.getId() + ":" + caseId).getBytes(StandardCharsets.UTF_8)).toString();
        eventPublisher.publish(new DomainEvent<>(eventId, "APPLICATION_DECLINED", app.getId(),
            MDC.get(CorrelationIdFilter.MDC_KEY), app.getFraudDeclinedAt(), payload));
    }

    private ApplicationDocument findByIdOrThrow(String applicationId) {
        return repository.findById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Application not found: " + applicationId));
    }
}
