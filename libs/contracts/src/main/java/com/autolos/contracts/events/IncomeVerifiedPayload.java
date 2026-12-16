package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

public record IncomeVerifiedPayload(
    String eventId,
    String applicationId,
    String applicantType,                  // "PRIMARY" or "CO_APPLICANT"
    String employerName,
    BigDecimal statedMonthlyIncome,
    BigDecimal projectedMonthlyIncome,
    BigDecimal ytdMonthlyIncome,
    BigDecimal verifiedMonthlyIncome,
    BigDecimal variancePercentage,
    boolean toleranceExceeded,             // true if variance > 10.00%
    String verificationStatus,             // "VERIFIED", "VARIANCE_EXCEEDED"
    String dispositionAction,              // "CLEARED", "ROUTED_TO_MANUAL_REVIEW"
    BigDecimal undisclosedMonthlyDebtDetected,
    Instant verifiedAt
) {}
