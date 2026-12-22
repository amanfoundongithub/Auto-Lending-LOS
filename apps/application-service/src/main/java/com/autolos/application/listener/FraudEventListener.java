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
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import javax.swing.text.html.Option;
import java.util.Objects;
import java.util.Optional;

@Slf4j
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
        log.info("[FRAUD ALERT LISTENER] Received event for fraud detection in applicationId={} (caseId={})",
            alert.applicationId(),
            alert.caseId());

        var current = fraudClient.getAssessment(alert.applicationId());
        if (current.disposition() == FraudDisposition.INVESTIGATING && current.fundingBlocked()
            && alert.caseId().equals(current.caseId())) {
            log.info("[FRAUD ALERT LISTENER] Applying safe-guard to review the application by risk analyst.");
            fraudService.applyFraudHold(alert.applicationId(), alert.caseId(), current.fraudScore());
        }

    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_FRAUD_HOLD_CLEARED)
    public void fraudCaseCleared(DomainEvent<?> event) {

        FraudCaseResolvedEvent resolution = objectMapper.convertValue(event.payload(), FraudCaseResolvedEvent.class);
        log.info("[FRAUD HOLD CLEARED LISTENER] Received event for clearing fraud hold for applicationId={} (caseId={})",
            resolution.applicationId(),
            resolution.caseId());

        var current = fraudClient.getAssessment(resolution.applicationId());
        log.info("[FRAUD HOLD CLEARED LISTENER] Resolved case details from fraud service (caseId={})", resolution.caseId());

        if(!resolution.caseId().equals(current.caseId()) || resolution.resolution() != current.disposition()) {
            log.warn("[FRAUD HOLD CLEARED LISTENER] ERROR: Discrepancy while checking for resolution. Aborting this flow.");
            return;
        }

        log.info("[FRAUD HOLD CLEARED LISTENER] Searching for loan application with applicationId={}", resolution.applicationId());

        Optional<ApplicationDocument> searchedApplication = repository.findById(resolution.applicationId());
        if(searchedApplication.isEmpty()) {
            log.warn("[FRAUD HOLD CLEARED LISTENER] No loan document found with given applicationId={}", resolution.applicationId());
            return;
        }
        String currentFraudStatus = searchedApplication.get().getFraudStatus();
        if(Objects.equals(currentFraudStatus, "PENDING_AUTO") || Objects.equals(currentFraudStatus, "PENDING_MANUAL")) {
            log.warn("[FRAUD HOLD CLEARED LISTENER] The current fraud case is still showing pending status. Please clear that before releasing hold");
            return;
        }

        fraudService.clearFraudHold(resolution.applicationId(), resolution.caseId());
        submissionService.resumeSubmission(resolution.applicationId());

        searchedApplication = repository.findById(resolution.applicationId());
        if (searchedApplication.get().getPendingFraudDecision() != null) {
            decisionService.updateDecision(searchedApplication.get().getId(), searchedApplication.get().getPendingFraudDecision());
        }

        searchedApplication = repository.findById(resolution.applicationId());
        if (searchedApplication.get().getPendingFraudContractId() != null) {
            contractService.recordContractGenerated(
                searchedApplication.get().getId(),
                searchedApplication.get().getPendingFraudContractId(),
                searchedApplication.get().getPendingFraudContractDocumentId());
        }

    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_FRAUD_CONFIRMED)
    public void fraudCaseConfirmed(DomainEvent<?> event) {

        FraudCaseResolvedEvent resolution = objectMapper.convertValue(event.payload(), FraudCaseResolvedEvent.class);
        log.info("[FRAUD CONFIRMED LISTENER] Received event for confirmation of fraud for applicationId={} (caseId={})",
            resolution.applicationId(),
            resolution.caseId());

        var current = fraudClient.getAssessment(resolution.applicationId());
        log.info("[FRAUD CONFIRMED LISTENER] Resolved case details from fraud service (caseId={})", resolution.caseId());

        if(!resolution.caseId().equals(current.caseId()) || resolution.resolution() != current.disposition()) {
            log.warn("[FRAUD CONFIRMED LISTENER] ERROR: Discrepancy while checking for resolution. Aborting this flow.");
            return;
        }

        log.info("[FRAUD CONFIRMED LISTENER] Searching for loan application with applicationId={}", resolution.applicationId());

        Optional<ApplicationDocument> searchedApplication = repository.findById(resolution.applicationId());
        if(searchedApplication.isEmpty()) {
            log.warn("[FRAUD CONFIRMED LISTENER] No loan document found with given applicationId={}", resolution.applicationId());
            return;
        }
        String currentFraudStatus = searchedApplication.get().getFraudStatus();
        if(Objects.equals(currentFraudStatus, "PENDING_AUTO") || Objects.equals(currentFraudStatus, "PENDING_MANUAL")) {
            log.warn("[FRAUD CONFIRMED LISTENER] The current fraud case is still showing pending status. Please clear that before confirmation.");
            return;
        }

        fraudService.declineForConfirmedFraud(resolution.applicationId(), resolution.caseId());

    }

}
