package com.autolos.decision.decisionService;

import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;

public interface DecisionRenderedService {
    void dispatchDecision(DecisionRenderedPayload payload);
    void dispatchAANGeneration(ApplicationDeclinedPayload payload);
}
