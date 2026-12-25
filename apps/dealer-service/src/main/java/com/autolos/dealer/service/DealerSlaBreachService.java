package com.autolos.dealer.service;

import com.autolos.contracts.events.TitleSlaBreachedPayload;

public interface DealerSlaBreachService {
    boolean processSlaBreach(TitleSlaBreachedPayload payload, String eventId);
    int getSlaBreachProbationThreshold();
    int getSlaBreachSuspensionThreshold();
}
