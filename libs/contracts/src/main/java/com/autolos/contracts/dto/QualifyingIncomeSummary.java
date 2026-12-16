package com.autolos.contracts.dto;

import com.autolos.contracts.enums.IncomeAssessmentStatus;

import java.math.BigDecimal;
import java.util.List;

public record QualifyingIncomeSummary(
    String applicationId,
    IncomeAssessmentStatus assessmentStatus,
    BigDecimal totalStatedMonthlyIncome,
    BigDecimal totalQualifyingMonthlyIncome,
    BigDecimal incomeVariancePercent,
    BigDecimal undisclosedMonthlyDebtDetected,
    int nsfOverdraftCount90d,
    List<String> warningFlags
) {}
