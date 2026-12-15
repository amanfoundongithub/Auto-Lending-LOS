package com.autolos.contracts.new_deal;

import java.math.BigDecimal;

public record EmploymentRecord(
    String employmentStatus,
    String employerName,
    String employerPhone,
    String designation,
    int monthsOnJob,
    BigDecimal statedGrossMonthlyIncome,
    BigDecimal otherMonthlyIncome
) {}
