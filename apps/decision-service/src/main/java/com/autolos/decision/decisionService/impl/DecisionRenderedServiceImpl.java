package com.autolos.decision.decisionService.impl;

import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.decision.decisionService.DecisionRenderedService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class DecisionRenderedServiceImpl implements DecisionRenderedService {

    private final EventPublisher eventPublisher;

    @Override
    public void dispatchDecision(DecisionRenderedPayload payload) {

        log.info("[DECISION DISPATCHER] Dispatching service result: {} to application-service",
            payload.decisionStatus());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<DecisionRenderedPayload> event = DomainEvent.of(
            ApplicationEvents.DECISION_RENDERED_EVENT,
            payload.applicationId(),
            correlationId,
            payload);
        try {
            eventPublisher.publish(event);
            log.info("[DECISION DISPATCHER] Successfully dispatched the result to application-service.");
        } catch (Exception ex) {
            log.error("[DECISION DISPATCHER] Error while sending message", ex);
        }

    }

    @Override
    public void dispatchAANGeneration(ApplicationDeclinedPayload payload) {

        log.info("[DECISION DISPATCHER] Dispatching service result (applicationId={}) to document-service",
            payload.applicationId());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationDeclinedPayload> event = DomainEvent.of(
            ApplicationEvents.AAN_GENERATION_EVENT,
            payload.applicationId(),
            correlationId,
            payload);
        try {
            eventPublisher.publish(event);
            log.info("[DECISION DISPATCHER] Successfully dispatched the result to document-service.");
        } catch (Exception ex) {
            log.error("[DECISION DISPATCHER] Error while sending message", ex);
        }

    }


}
