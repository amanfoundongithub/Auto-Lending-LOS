package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationDecisionService;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationDecisionServiceImpl implements ApplicationDecisionService {

    private final LoanApplicationRepository repository;
    private final EventPublisher eventPublisher;

    @Override
    public void updateDecision(String applicationId, DecisionRenderedPayload payload) {

        log.info("[APPLICATION_DECISION_UPDATE] Received decision update request for applicationId={}", applicationId);
        LoanApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.SUBMITTED && doc.getStatus() != ApplicationStatus.IN_REVIEW) {
            throw new IllegalStateException(
                "Application must be in SUBMITTED/IN_REVIEW state before applying a decision. Current: "
                    + doc.getStatus());
        }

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
            Instant.now());

        doc.setSnapshot(snapshot);
        doc.setRateLockExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));

        if (payload.decisionStatus() == ApplicationStatus.DECIDED_COUNTER_OFFER) {
            doc.setStatus(ApplicationStatus.DECIDED_COUNTER_OFFER);
            doc.setActiveCounterOffer(payload.counterOffer());
            log.info("[COUNTER OFFER ISSUED] AppId='{}', CounterLoan='${}', AdditionalDown='${}'",
                applicationId, payload.counterOffer().counterLoanAmount(),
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
                publishReadyForContract(doc);
            }
        } else {
            doc.setStatus(payload.decisionStatus());
        }
        doc.setUpdatedAt(Instant.now());
        repository.save(doc);
    }

    private void publishReadyForContract(LoanApplicationDocument doc) {
        ApplicationReadyForContractPayload payload = new ApplicationReadyForContractPayload(
            doc.getId(),
            doc.getDealerId(),
            doc.getCustomerId(),
            doc.getPrimaryApplicant().firstName() + " " + doc.getPrimaryApplicant().lastName(),
            doc.getVehicle().vin(),
            doc.getSnapshot() != null ? doc.getSnapshot().approvedAmount()
                : doc.getDealStructure().requestedLoanAmount(),
            doc.getSnapshot() != null ? doc.getSnapshot().contractApr() : null,
            doc.getDealStructure().tenorMonths(),
            Instant.now());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationReadyForContractPayload> event = DomainEvent.of(
            ApplicationEvents.APPLICATION_READY_FOR_CONTRACT_EVENT,
            doc.getId(),
            correlationId,
            payload);

        eventPublisher.publish(event);
    }

}
