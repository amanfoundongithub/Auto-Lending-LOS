package com.autolos.contracts.enums;

public enum IncomeAssessmentStatus {
    PENDING,
    AUTO_VERIFIED,
    UW_VERIFIED,
    REQUIRES_MANUAL_REVIEW,
    REJECTED;

    public boolean isManualDisposition() {
        return this.equals(REQUIRES_MANUAL_REVIEW);
    }
}
