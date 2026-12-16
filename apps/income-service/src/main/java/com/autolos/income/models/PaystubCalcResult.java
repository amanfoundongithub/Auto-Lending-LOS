package com.autolos.income.models;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record PaystubCalcResult(
    BigDecimal verifiedBaseMonthly,
    BigDecimal verifiedVariableMonthly,
    BigDecimal qualifyingMonthlyTotal,
    String calculationNotes
) {}
