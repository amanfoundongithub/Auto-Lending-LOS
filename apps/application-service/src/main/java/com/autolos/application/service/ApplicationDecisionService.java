package com.autolos.application.service;

import com.autolos.contracts.events.DecisionRenderedPayload;

public interface ApplicationDecisionService {
    void updateDecision(String applicationId, DecisionRenderedPayload payload);
}
