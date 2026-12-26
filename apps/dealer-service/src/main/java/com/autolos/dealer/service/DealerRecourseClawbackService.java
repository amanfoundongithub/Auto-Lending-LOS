package com.autolos.dealer.service;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.RecourseClawbackPayload;

public interface DealerRecourseClawbackService {
    void performRecourse(DomainEvent<RecourseClawbackPayload> event);
}
