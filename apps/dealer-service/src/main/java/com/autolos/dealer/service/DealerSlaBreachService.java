package com.autolos.dealer.service;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.TitleSlaBreachedPayload;

public interface DealerSlaBreachService {
    void processSlaBreach(DomainEvent<TitleSlaBreachedPayload> event);
    int getSlaBreachProbationThreshold();
    int getSlaBreachSuspensionThreshold();
}
