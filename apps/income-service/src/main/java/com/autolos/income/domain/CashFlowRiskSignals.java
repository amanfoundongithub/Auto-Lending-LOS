package com.autolos.income.domain;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record CashFlowRiskSignals(
    int monthsAnalyzed,
    BigDecimal averageMonthlyInflow,
    BigDecimal averageMonthlyOutflow,
    int nsfOverdraftCount,
    BigDecimal undisclosedMonthlyDebtDetected,
    List<String> warningFlags
) {
    public static CashFlowRiskSignals empty() {
        return new CashFlowRiskSignals(0, BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, List.of());
    }
}
