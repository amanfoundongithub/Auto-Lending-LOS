package com.autolos.decision.models;

import java.math.BigDecimal;

public record RateRefreshRequest(
        String creditTier,
        int tenorMonths,
        BigDecimal totalFinanced,
        BigDecimal dealerMarkupRate
) {}