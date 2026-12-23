package com.autolos.decision.listener;

import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.UnderwriterManualOverride;
import com.autolos.decision.manualDecision.ManualDecisionService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class ManualDecisionRequestedListener {

    private final ManualDecisionService manualDecisionService;
    private final EventPublisher eventPublisher;

    @RabbitListener(queues = MessagingConstants.QUEUE_DECISION_MANUAL_DECISION_REQUESTED)
    public void onManualDecisionRequested(
        DomainEvent<UnderwriterManualOverride> event,
        @Header(name = CorrelationIdFilter.CORRELATION_ID_HEADER, required = false) String correlationId
    ) {
        log.info("[RABBITMQ CONSUME] CorrelationId: {}", correlationId);
        UnderwriterManualOverride payload = event.payload();
        log.info("[RABBITMQ CONSUME] Type='{}', AppId='{}', Action='{}', Underwriter='{}'",
            event.eventType(), event.aggregateId(),
            payload.request().action(), payload.request().underwriterId());

        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }

        try {
            log.info("[RABBITMQ CONSUME] Received ManualDecisionRequestedEvent for AppId='{}'", event.aggregateId());

            DecisionRenderedPayload decision = manualDecisionService.apply(
                payload.currentSnapshot(),
                payload.dealerId(),
                payload.tenor(),
                payload.requestedMarkup(),
                payload.request()
            );

            if (decision.decisionStatus() == ApplicationStatus.DECIDED_DECLINED) {
                log.warn("[MANUAL UNDERWRITING DECLINED] AppId='{}', Reasons={}",
                    decision.applicationId(), decision.adverseActionReasons());
            } else {
                log.info("[MANUAL UNDERWRITING DECIDED] AppId='{}', Status='{}', ApprovedAmount='{}'",
                    decision.applicationId(), decision.decisionStatus(), decision.approvedAmount());
            }

            eventPublisher.publish(DomainEvent.of(
                "DECISION_RENDERED",
                decision.applicationId(),
                MDC.get(CorrelationIdFilter.MDC_KEY),
                decision
            ));

            log.info("[DECISION_RENDERED EMITTED] AppId='{}', Status='{}'",
                decision.applicationId(), decision.decisionStatus());

        } catch (Exception ex) {
            log.error("Failed to process manual decision request for AppId='{}'", event.aggregateId(), ex);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}
