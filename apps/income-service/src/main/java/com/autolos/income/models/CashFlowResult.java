package com.autolos.income.models;

import com.autolos.income.domain.CashFlowRiskSignals;

import java.math.BigDecimal;

public record CashFlowResult(
    BigDecimal qualifyingMonthlyIncome,
    CashFlowRiskSignals riskSignals,
    String calculationNotes
) {}
