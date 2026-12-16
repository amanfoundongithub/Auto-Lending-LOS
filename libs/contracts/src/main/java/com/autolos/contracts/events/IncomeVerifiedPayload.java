package com.autolos.contracts.events;

import com.autolos.contracts.enums.IncomeAssessmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record IncomeVerifiedPayload(
    String eventId,
    String applicationId,
    IncomeAssessmentStatus assessmentStatus,
    BigDecimal totalQualifyingMonthlyIncome,
    BigDecimal undisclosedMonthlyDebtDetected,
    boolean varianceThresholdExceeded,
    Instant verifiedAt
) {}
