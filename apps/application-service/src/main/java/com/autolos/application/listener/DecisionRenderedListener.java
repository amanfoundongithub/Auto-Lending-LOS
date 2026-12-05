package com.autolos.application.listener;

import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.MessagingConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class DecisionRenderedListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(DecisionRenderedListener.class);

    private final LoanApplicationService applicationService;

    public DecisionRenderedListener(LoanApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_DECISION_RENDERED)
    public void onDecisionRendered(
        DomainEvent<DecisionRenderedPayload> event,
        @Header(name = CorrelationIdFilter.CORRELATION_ID_HEADER, required = false) String correlationId
    ) {
        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }
        try {
            LOGGER.info("[DECISION_RENDERED_CONSUMER] Received DecisionRenderedEvent for AppId='{}' -> Result='{}'",
                    event.aggregateId(), 
                    event.payload().decisionStatus());
            applicationService.updateDecision(event.aggregateId(), event.payload());
        } catch (Exception ex) {
            LOGGER.error("Failed to update application with decision result", ex);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}