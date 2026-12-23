package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record RateRefreshRequest(
    String applicationId,
    String dealerId,
    String creditTier,
    int tenorMonths,
    BigDecimal totalFinanced,
    BigDecimal dealerMarkupRate
) {}
