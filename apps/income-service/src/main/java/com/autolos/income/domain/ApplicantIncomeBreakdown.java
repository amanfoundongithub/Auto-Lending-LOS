package com.autolos.income.domain;

import com.autolos.contracts.enums.EmploymentType;
import com.autolos.contracts.enums.IncomeVerificationMethod;
import lombok.Builder;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record ApplicantIncomeBreakdown(
    String customerId,
    String applicantRole,
    EmploymentType employmentType,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal statedMonthlyGross,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal verifiedBaseMonthly,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal verifiedVariableMonthly,
    @Field(targetType = FieldType.DECIMAL128) BigDecimal qualifyingMonthlyTotal,
    IncomeVerificationMethod methodUsed,
    List<String> sourceDocumentIds,
    String calculationNotes
) {}
