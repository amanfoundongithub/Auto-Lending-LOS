package com.autolos.messaging;

import com.autolos.contracts.events.DomainEvent;

public interface EventPublisher {
    <T> void publish(DomainEvent<T> event);
}