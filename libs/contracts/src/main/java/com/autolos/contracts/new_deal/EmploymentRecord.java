package com.autolos.contracts.new_deal;

public record EmploymentRecord(
    String employmentStatus,
    String employerName,
    String employerPhone,
    String designation,
    int monthsOnJob,
    float statedGrossMonthlyIncome,
    float otherMonthlyIncome
) {}
