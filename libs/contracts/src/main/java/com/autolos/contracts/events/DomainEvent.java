package com.autolos.contracts.events;

import java.time.Instant;
import java.util.UUID;

public record DomainEvent<T>(
    String eventId,
    String eventType,
    String aggregateId,
    String correlationId,
    Instant timestamp,
    T payload
) {
    public static <T> DomainEvent<T> of(String eventType, String aggregateId, String correlationId, T payload) {
        return new DomainEvent<>(
            UUID.randomUUID().toString(),
            eventType,
            aggregateId,
            correlationId,
            Instant.now(),
            payload
        );
    }
}
