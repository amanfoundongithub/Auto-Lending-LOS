package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record DealerReserveDetails(
        BigDecimal requestedMarkupRate,
        BigDecimal allowedMarkupRate,
        BigDecimal buyRate,
        BigDecimal contractApr,
        BigDecimal contractMonthlyPayment,
        BigDecimal buyRateMonthlyPayment,
        BigDecimal monthlySpread,
        BigDecimal totalInterestSpread,
        BigDecimal dealerSplitPercentage,
        BigDecimal dealerReserveAmount,
        BigDecimal lenderRetainedAmount,
        int recourseDays
    ) {}