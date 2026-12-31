package com.autolos.income.domain;

import lombok.Builder;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record CashFlowRiskSignals(
    int monthsAnalyzed,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal averageMonthlyInflow,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal averageMonthlyOutflow,
    int nsfOverdraftCount,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal undisclosedMonthlyDebtDetected,
    List<String> warningFlags
) {
    public static CashFlowRiskSignals empty() {
        return new CashFlowRiskSignals(0, BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, List.of());
    }

    public BigDecimal monthlyCashFlow() {
        return averageMonthlyInflow.subtract(averageMonthlyOutflow);
    }
}
