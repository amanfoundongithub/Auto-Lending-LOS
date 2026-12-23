package com.autolos.contracts.events;

import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;

import java.math.BigDecimal;

public record UnderwriterManualOverride(
    String applicationId,
    DecisionRenderedPayload currentSnapshot,
    String dealerId,
    int tenor,
    BigDecimal requestedMarkup,
    ManualUnderwritingDecisionRequest request
) {}
