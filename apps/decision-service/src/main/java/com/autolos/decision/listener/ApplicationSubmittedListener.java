package com.autolos.decision.listener;

import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.decision.service.DecisionRenderedService;
import com.autolos.decision.service.UnderwritingEngine;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;

import java.time.Instant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class ApplicationSubmittedListener {

    private final UnderwritingEngine underwritingEngine;
    private final EventPublisher     eventPublisher;
    private final DecisionRenderedService decisionRenderedService;

    @RabbitListener(queues = MessagingConstants.QUEUE_DECISION_APPLICATION_SUBMITTED)
    public void onApplicationSubmitted(
        DomainEvent<ApplicationSubmittedPayload> event,
        @Header(name = CorrelationIdFilter.CORRELATION_ID_HEADER, required = false) String correlationId
    ) {
        log.info("[RABBITMQ CONSUME] CorrelationId: {}", correlationId);
        ApplicationSubmittedPayload submission = event.payload();
        log.info("[RABBITMQ CONSUME] Type='{}', AppId='{}', CoApplicants={}, Scenarios={}, SelectedScenario='{}'",
            event.eventType(), event.aggregateId(), submission.coApplicants().size(),
            submission.dealScenarios().size(), submission.selectedDealScenarioId());

        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }

        try {
            log.info("[RABBITMQ CONSUME] Received ApplicationSubmittedEvent for AppId='{}'", event.aggregateId());

            // 1. Run Underwriting Engine
            DecisionRenderedPayload decision = underwritingEngine.evaluate(event.payload());
            if (decision.decisionStatus() == ApplicationStatus.DECIDED_DECLINED) {
                log.warn("[UNDERWRITING DECLINED] AppId='{}', Scenario='{}', Reasons={}",
                    decision.applicationId(), decision.evaluatedScenarioId(), decision.adverseActionReasons());
            } else {
                log.info("[UNDERWRITING DECIDED] AppId='{}', Scenario='{}', Status='{}'", decision.applicationId(),
                    decision.evaluatedScenarioId(), decision.decisionStatus());
            }

            // 2. Publish DECISION_RENDERED back to topic exchange
            decisionRenderedService.dispatchDecision(decision);

            if (decision.decisionStatus() == ApplicationStatus.DECIDED_DECLINED) {
                ApplicationDeclinedPayload declinedPayload = new ApplicationDeclinedPayload(
                        event.payload().applicationId(),
                        event.payload().dealerId(),
                        event.payload().customerId(),
                        event.payload().primaryApplicant(),
                        event.payload().coApplicant(),
                        decision.primaryCreditScore() != null ? decision.primaryCreditScore() : decision.creditScore(),
                        decision.coApplicantCreditScore(),
                        "Experian Automotive Services, Inc.",
                        decision.adverseActionReasons(),
                        Instant.now(),
                        event.payload().coApplicants(),
                        decision.coApplicantCreditScores());

                decisionRenderedService.dispatchAANGeneration(declinedPayload);
                log.info("[APPLICATION_DECLINED EMITTED] AppId='{}', Reasons={}",
                        decision.applicationId(), decision.adverseActionReasons());
            }

        } catch (Exception ex) {
            log.error("Failed to process submitted application", ex);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}
