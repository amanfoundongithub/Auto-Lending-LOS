package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationDecisionService;
import com.autolos.application.service.FraudHoldGuard;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.dto.PolicyOverrideRecord;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.UnderwriterManualOverride;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationDecisionServiceImpl implements ApplicationDecisionService {

    private final ApplicationRepository  repository;
    private final ApplicationContractService contractService;
    private final EventPublisher             eventPublisher;
    private final ApplicationMapper          mapper;

    @Override
    public void updateDecision(String applicationId, DecisionRenderedPayload payload) {

        log.info("[APPLICATION_DECISION_UPDATE] Received decision update request for applicationId={}", applicationId);
        ApplicationDocument draft = repository.findById(applicationId).orElse(null);
        if (draft != null && draft.isFraudHoldActive()) {
            draft.setPendingFraudDecision(payload);
            repository.save(draft);
            return;
        }
        if (draft != null && draft.getStatus() == ApplicationStatus.DRAFT) {
            updateDraftDecision(draft, payload);
            return;
        }

        ApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.SUBMITTED
            && doc.getStatus() != ApplicationStatus.IN_REVIEW
            && doc.getStatus() != ApplicationStatus.PENDING_MANUAL_REVIEW) {
            throw new IllegalStateException(
                "Application must be in SUBMITTED/IN_REVIEW/PENDING_MANUAL_REVIEW state before applying a decision. Current: "
                    + doc.getStatus());
        }

        UnderwritingSnapshot prev = doc.getSnapshot();
        UnderwritingSnapshot snapshot = new UnderwritingSnapshot(
            payload.decisionStatus() != null ? payload.decisionStatus().name() : null,
            payload.creditTier() != null ? payload.creditTier().name() : null,
            payload.creditScore(),
            payload.primaryCreditScore(),
            payload.coApplicantCreditScore(),
            payload.approvedAmount(),
            payload.buyRate(),
            payload.contractApr(),
            payload.ltvRatio(),
            payload.dtiRatio(),
            payload.ptiRatio(),
            payload.requiredStipulations(),
            payload.adverseActionReasons(),
            payload.counterOffer(),
            payload.dealerReserve(),
            payload.complianceCheckResult(),
            Instant.now(),
            payload.evaluatedScenarioId(),
            payload.coApplicantCreditScores(),
            prev != null ? prev.decisionSource() : null,
            prev != null ? prev.decidedByUserId() : null,
            prev != null ? prev.approvedTermMonths() : null,
            payload.dealerReserve() != null
                ? payload.dealerReserve().contractMonthlyPayment()
                : (prev != null ? prev.approvedMonthlyPayment() : null),
            payload.householdExposureAtDecision(),
            payload.kycVerificationStatus(),
            prev != null && prev.policyOverrides() != null ? prev.policyOverrides() : List.of()
        );

        doc.setSnapshot(snapshot);
        doc.setRateLockExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));

        applyRenderedDecision(doc, payload);
        doc.setPendingFraudDecision(null);
        doc.setUpdatedAt(Instant.now());
        repository.save(doc);
    }

    private void updateDraftDecision(ApplicationDocument draft, DecisionRenderedPayload payload) {
        if (draft.getStatus() != ApplicationStatus.SUBMITTED && draft.getStatus() != ApplicationStatus.IN_REVIEW) {
            throw new IllegalStateException("Application must be submitted before applying a decision: " + draft.getStatus());
        }
        var selectedOption = draft.getDealerOptions() == null ? null : draft.getDealerOptions().stream()
            .filter(com.autolos.application.domain.DealerOptionDetails::isSelected)
            .findFirst().orElse(null);
        var reserve = payload.dealerReserve();
        UnderwritingSnapshot snapshot = new UnderwritingSnapshot(
            payload.decisionStatus() == null ? null : payload.decisionStatus().name(),
            payload.creditTier() == null ? null : payload.creditTier().name(),
            payload.creditScore(),
            payload.primaryCreditScore(),
            payload.coApplicantCreditScore(),
            payload.approvedAmount(),
            payload.buyRate(),
            payload.contractApr(),
            payload.ltvRatio(),
            payload.dtiRatio(),
            payload.ptiRatio(),
            payload.requiredStipulations(),
            payload.adverseActionReasons(),
            payload.counterOffer(),
            reserve,
            payload.complianceCheckResult(),
            payload.decidedAt(),
            payload.evaluatedScenarioId(),
            payload.coApplicantCreditScores(),
            "AUTO_ENGINE",
            "SYSTEM",
            selectedOption == null ? null : selectedOption.getRequestedTermMonths(),
            reserve == null ? null : reserve.contractMonthlyPayment(),
            payload.householdExposureAtDecision(),
            payload.kycVerificationStatus(),
            List.of());

        draft.setUnderwritingSnapshot(snapshot);
        List<StipulationItem> stips = payload.requiredStipulations() == null ? List.of()
            : payload.requiredStipulations().stream().map(StipulationItem::new).toList();
        draft.setStipulations(new ArrayList<>(stips));
        if (payload.decisionStatus() != null) draft.setStatus(payload.decisionStatus());
        draft.setUpdatedAt(Instant.now());
        repository.save(draft);
    }

    private void applyRenderedDecision(ApplicationDocument doc, DecisionRenderedPayload payload) {
        if (payload.decisionStatus() == ApplicationStatus.DECIDED_COUNTER_OFFER) {
            doc.setStatus(ApplicationStatus.DECIDED_COUNTER_OFFER);
            doc.setActiveCounterOffer(payload.counterOffer());
            log.info("[COUNTER OFFER ISSUED] AppId='{}', CounterLoan='${}', AdditionalDown='${}'",
                doc.getId(), payload.counterOffer().counterLoanAmount(),
                payload.counterOffer().additionalDownPaymentRequired());
        } else if (payload.decisionStatus() == ApplicationStatus.DECIDED_APPROVED) {
            if (payload.requiredStipulations() != null && !payload.requiredStipulations().isEmpty()) {
                List<StipulationItem> items = payload.requiredStipulations().stream()
                    .map(StipulationItem::new)
                    .toList();
                doc.setStipulations(new ArrayList<>(items));
                doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
            } else {
                doc.setStipulations(new ArrayList<>());
                doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
                contractService.publishReadyForContract(doc);
            }
        } else {
            doc.setStatus(payload.decisionStatus());
        }
    }

    @Override
    public ApplicationResponse applyUnderwriterDecision(String applicationId, ManualUnderwritingDecisionRequest request) {
        ApplicationDocument doc = findApplication(applicationId);
        FraudHoldGuard.requireNoHold(doc);
        requireManualReview(doc);

        BigDecimal approvedAmt = request.approvedAmountOverride() != null
            ? request.approvedAmountOverride()
            : doc.getDealStructure().requestedLoanAmount();
        BigDecimal discountBps = request.discretionaryRateDiscountBps() != null
            ? request.discretionaryRateDiscountBps()
            : BigDecimal.ZERO;

        recordOverride(doc, request, approvedAmt, discountBps);

        DecisionRenderedPayload currentSnapshot = mapper.toDecisionRenderedPayload(doc.getId(), doc.getSnapshot());
        UnderwriterManualOverride eventPayload = new UnderwriterManualOverride(
            doc.getId(),
            currentSnapshot,
            doc.getDealerId(),
            doc.getDealStructure().tenorMonths(),
            doc.getDealStructure().dealerMarkupRate(),
            request
        );

        eventPublisher.publish(DomainEvent.of(
            "MANUAL_DECISION_REQUESTED",
            doc.getId(),
            MDC.get(CorrelationIdFilter.MDC_KEY),
            eventPayload
        ));

        doc.setUpdatedAt(Instant.now());
        log.info("[MANUAL_DECISION_REQUESTED EMITTED] AppId='{}' by '{}', Action='{}'",
            applicationId, request.underwriterId(), request.action());
        return mapper.toResponse(repository.save(doc));
    }

    @Override
    public List<ApplicationResponse> getManualReviewQueue() {
        return repository.findByStatus(ApplicationStatus.PENDING_MANUAL_REVIEW)
            .stream()
            .map(this::toRes)
            .toList();
    }

    private ApplicationDocument findApplication(String applicationId) {
        return repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));
    }

    private void requireManualReview(ApplicationDocument doc) {
        if (doc.getStatus() != ApplicationStatus.PENDING_MANUAL_REVIEW) {
            throw new IllegalStateException(
                "Only applications in PENDING_MANUAL_REVIEW can receive underwriter overrides. Current: "
                    + doc.getStatus());
        }
    }

    private void recordOverride(ApplicationDocument doc, ManualUnderwritingDecisionRequest request,
            BigDecimal approvedAmt, BigDecimal discountBps) {
        PolicyOverrideRecord audit = new PolicyOverrideRecord(
            request.underwriterId(),
            request.underwriterRole() != null ? request.underwriterRole() : "SENIOR_UNDERWRITER",
            request.overrideType() != null ? request.overrideType() : "CAPACITY_EXCEPTION",
            doc.getSnapshot().approvedAmount(),
            approvedAmt,
            discountBps,
            request.reasonCode() != null ? request.reasonCode() : "STRONG_COMPENSATING_FACTORS",
            request.justificationNotes(),
            request.compensatingFactors(),
            Instant.now());

        List<PolicyOverrideRecord> overrides = doc.getUnderwriterOverrides() != null ? doc.getUnderwriterOverrides()
            : new ArrayList<>();
        overrides.add(audit);
        doc.setUnderwriterOverrides(overrides);
    }


    private ApplicationResponse toRes(ApplicationDocument doc) {
        return mapper.toResponse(doc);
    }

}
