package com.autolos.application.listener;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationDecisionService;
import com.autolos.application.service.ApplicationFraudService;
import com.autolos.application.service.ApplicationSubmissionService;
import com.autolos.application.service.FraudReviewClient;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FraudAlertRaisedEvent;
import com.autolos.contracts.events.FraudCaseResolvedEvent;
import com.autolos.messaging.MessagingConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FraudEventListener {
    private final ApplicationFraudService fraudService;
    private final ApplicationSubmissionService submissionService;
    private final ApplicationDecisionService decisionService;
    private final ApplicationContractService contractService;
    private final ApplicationRepository repository;
    private final FraudReviewClient fraudClient;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_FRAUD_ALERT_RAISED)
    public void onAlert(DomainEvent<?> event) {
        FraudAlertRaisedEvent alert = objectMapper.convertValue(event.payload(), FraudAlertRaisedEvent.class);
        var current = fraudClient.getAssessment(alert.applicationId());
        if (current.disposition() == FraudDisposition.INVESTIGATING && current.fundingBlocked()
            && alert.caseId().equals(current.caseId())) {
            fraudService.applyFraudHold(alert.applicationId(), alert.caseId(), current.fraudScore());
        }
    }

    @RabbitListener(queues = {MessagingConstants.QUEUE_APPLICATION_FRAUD_HOLD_CLEARED,
        MessagingConstants.QUEUE_APPLICATION_FRAUD_CONFIRMED})
    public void onResolution(DomainEvent<?> event) {
        FraudCaseResolvedEvent resolution = objectMapper.convertValue(event.payload(), FraudCaseResolvedEvent.class);
        var current = fraudClient.getAssessment(resolution.applicationId());
        if (!resolution.caseId().equals(current.caseId()) || resolution.resolution() != current.disposition()) {
            return;
        }
        ApplicationDocument pending = repository.findById(resolution.applicationId()).orElseThrow();
        if ("PENDING_AUTO".equals(pending.getFraudStatus())
            || "PENDING_MANUAL".equals(pending.getFraudStatus())) {
            throw new IllegalStateException("Fraud assessment is still being recorded for " + pending.getId());
        }
        if (resolution.resolution() == FraudDisposition.CONFIRMED_FRAUD) {
            fraudService.declineForConfirmedFraud(resolution.applicationId(), resolution.caseId());
        } else if (resolution.resolution() == FraudDisposition.FALSE_POSITIVE) {
            fraudService.clearFraudHold(resolution.applicationId(), resolution.caseId());
            submissionService.resumeSubmission(resolution.applicationId());
            ApplicationDocument app = repository.findById(resolution.applicationId()).orElseThrow();
            if (app.getPendingFraudDecision() != null) {
                decisionService.updateDecision(app.getId(), app.getPendingFraudDecision());
            }
            app = repository.findById(resolution.applicationId()).orElseThrow();
            if (app.getPendingFraudContractId() != null) {
                contractService.recordContractGenerated(app.getId(), app.getPendingFraudContractId(),
                    app.getPendingFraudContractDocumentId());
            }
        }
    }
}
