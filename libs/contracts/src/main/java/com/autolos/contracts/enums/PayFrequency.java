package com.autolos.contracts.enums;

public enum PayFrequency {
    WEEKLY(52),
    BI_WEEKLY(26),
    SEMI_MONTHLY(24),
    MONTHLY(12);

    private final int periodsPerYear;

    PayFrequency(int periodsPerYear) {
        this.periodsPerYear = periodsPerYear;
    }

    public int getPeriodsPerYear() {
        return periodsPerYear;
    }
}