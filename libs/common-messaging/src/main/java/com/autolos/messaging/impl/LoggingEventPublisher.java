package com.autolos.messaging.impl;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class LoggingEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public <T> void publish(DomainEvent<T> event) {
        String mdcCorrelationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        String activeCorrelationId = event.correlationId() != null 
            ? event.correlationId() 
            : (mdcCorrelationId != null ? mdcCorrelationId : "N/A");

        log.info("[EVENT DISPATCHED] eventType={} aggregateId={} eventId={} correlationId={} payload={}",
                event.eventType(),
                event.aggregateId(),
                event.eventId(),
                activeCorrelationId,
                event.payload());
    }
}