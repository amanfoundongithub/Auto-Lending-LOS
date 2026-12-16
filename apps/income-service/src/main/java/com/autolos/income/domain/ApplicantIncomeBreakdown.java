package com.autolos.income.domain;

import com.autolos.contracts.enums.EmploymentType;
import com.autolos.contracts.enums.IncomeVerificationMethod;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ApplicantIncomeBreakdown(
    String customerId,
    String applicantRole,
    EmploymentType employmentType,
    BigDecimal statedMonthlyGross,
    BigDecimal verifiedBaseMonthly,
    BigDecimal verifiedVariableMonthly,
    BigDecimal qualifyingMonthlyTotal,
    IncomeVerificationMethod methodUsed,
    String calculationNotes
) {}
