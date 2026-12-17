package com.autolos.application.listener;

import com.autolos.application.service.ApplicationDecisionService;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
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
public class DecisionRenderedListener {

    private final ApplicationDecisionService decisionService;

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_DECISION_RENDERED)
    public void onDecisionRendered(
        DomainEvent<DecisionRenderedPayload> event,
        @Header(name = CorrelationIdFilter.CORRELATION_ID_HEADER, required = false) String correlationId
    ) {
        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }
        try {
            log.info("[DECISION_RENDERED_CONSUMER] Received DecisionRenderedEvent for AppId='{}' -> Result='{}'",
                    event.aggregateId(),
                    event.payload().decisionStatus());
            decisionService.updateDecision(event.aggregateId(), event.payload());
        } catch (Exception ex) {
            log.error("Failed to update application with decision result", ex);
            throw ex;
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}
