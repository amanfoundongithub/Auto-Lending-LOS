package com.autolos.decision.listener;

import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.decision.service.UnderwritingEngine;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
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
public class ApplicationSubmittedListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationSubmittedListener.class);

    private final UnderwritingEngine underwritingEngine;
    private final EventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public ApplicationSubmittedListener(
            UnderwritingEngine underwritingEngine,
            EventPublisher eventPublisher,
            ObjectMapper objectMapper) {
        this.underwritingEngine = underwritingEngine;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_DECISION_APPLICATION_SUBMITTED)
    public void onApplicationSubmitted(
            Object rawMessage,
            @Header(name = CorrelationIdFilter.CORRELATION_ID_HEADER, required = false) String correlationId) {

        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        }

        try {
            // Re-hydrate envelope payload
            DomainEvent<ApplicationSubmittedPayload> event = objectMapper.convertValue(
                    rawMessage,
                    new TypeReference<>() {});

            log.info("[RABBITMQ CONSUME] Received ApplicationSubmittedEvent for AppId='{}'", event.aggregateId());

            // 1. Run Underwriting Engine
            DecisionRenderedPayload decision = underwritingEngine.evaluate(event.payload());

            // 2. Publish DECISION_RENDERED back to topic exchange
            DomainEvent<DecisionRenderedPayload> decisionEvent = DomainEvent.of(
                    "DECISION_RENDERED",
                    decision.applicationId(),
                    correlationId != null ? correlationId : event.correlationId(),
                    decision);

            eventPublisher.publish(decisionEvent);

        } catch (Exception ex) {
            log.error("Failed to process submitted application", ex);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}