package com.autolos.decision.manualDecision;

import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.events.DecisionRenderedPayload;

import java.math.BigDecimal;

public interface ManualDecisionService {
    DecisionRenderedPayload apply(
        DecisionRenderedPayload currentSnapshot,
        String dealerId,
        int tenor,
        BigDecimal requestedMarkup,
        ManualUnderwritingDecisionRequest request);
}
