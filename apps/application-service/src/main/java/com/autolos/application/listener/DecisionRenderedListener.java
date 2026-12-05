package com.autolos.application.listener;

import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.MessagingConstants;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class DecisionRenderedListener {

    private static final Logger log = LoggerFactory.getLogger(DecisionRenderedListener.class);

    private final LoanApplicationService applicationService;
    private final ObjectMapper objectMapper;

    public DecisionRenderedListener(LoanApplicationService applicationService, ObjectMapper objectMapper) {
        this.applicationService = applicationService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_DECISION_RENDERED)
    public void onDecisionRendered(
            Object rawMessage,
            @Header(name = CorrelationIdFilter.CORRELATION_ID_HEADER, required = false) String correlationId) {

        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }

        try {
            DomainEvent<DecisionRenderedPayload> event = objectMapper.convertValue(
                    rawMessage,
                    new TypeReference<>() {});

            log.info("[RABBITMQ CONSUME] Received DecisionRenderedEvent for AppId='{}' -> Result='{}'",
                    event.aggregateId(), event.payload().decisionStatus());

            applicationService.updateDecision(event.aggregateId(), event.payload().decisionStatus());

        } catch (Exception ex) {
            log.error("Failed to update application with decision result", ex);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}