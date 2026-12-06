package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CounterOfferDetails(
        String counterOfferId,
        BigDecimal originalRequestedLoanAmount,
        BigDecimal counterLoanAmount,
        BigDecimal originalDownPayment,
        BigDecimal requiredTotalDownPayment,
        BigDecimal additionalDownPaymentRequired,
        BigDecimal maxAllowableLtv,
        BigDecimal currentLtv,
        Integer proposedTenorMonths,
        String reason,
        Instant expiresAt
    ) {}