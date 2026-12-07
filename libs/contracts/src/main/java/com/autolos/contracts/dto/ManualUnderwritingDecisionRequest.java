package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.util.List;

public record ManualUnderwritingDecisionRequest(
        String underwriterId,
        String underwriterRole,
        String action,
        BigDecimal approvedAmountOverride,
        BigDecimal discretionaryRateDiscountBps,
        String overrideType,
        String reasonCode,
        String justificationNotes,
        List<String> compensatingFactors,
        List<String> customStipulationsToAdd,
        List<String> adverseReasonsIfDeclined
) {}