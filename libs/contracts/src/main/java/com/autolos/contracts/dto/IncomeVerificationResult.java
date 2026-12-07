package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record IncomeVerificationResult(
        String applicantType,
        String employerName,
        BigDecimal statedMonthlyIncome,
        BigDecimal projectedMonthlyIncome,
        BigDecimal ytdMonthlyIncome,
        BigDecimal verifiedMonthlyIncome,
        BigDecimal variancePercentage,
        boolean toleranceExceeded, // true if variance > 10.00%
        String verificationStatus, // "VERIFIED", "VARIANCE_EXCEEDED"
        String dispositionAction,  // "CLEARED", "ROUTED_TO_MANUAL_REVIEW"
        Instant verifiedAt
) {}