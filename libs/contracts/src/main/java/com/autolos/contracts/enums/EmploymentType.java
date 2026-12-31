package com.autolos.contracts.enums;

public enum EmploymentType {
    SALARIED,
    SELF_EMPLOYED,
    GIG,
    RETIRED;

    public static EmploymentType from(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return EmploymentType.SALARIED;
        }
        try {
            return EmploymentType.valueOf(rawStatus.trim().toUpperCase());
        } catch (IllegalArgumentException _) {
            return EmploymentType.SALARIED;
        }
    }

}
