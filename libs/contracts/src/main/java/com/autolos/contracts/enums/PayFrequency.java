package com.autolos.contracts.enums;

import java.math.BigDecimal;

public enum PayFrequency {
    WEEKLY(52),
    BI_WEEKLY(26),
    SEMI_MONTHLY(24),
    MONTHLY(12);

    private final BigDecimal periodsPerYear;

    PayFrequency(int periodsPerYear) {
        this.periodsPerYear = BigDecimal.valueOf(periodsPerYear);
    }

    public BigDecimal getPeriodsPerYear() {
        return periodsPerYear;
    }
}
