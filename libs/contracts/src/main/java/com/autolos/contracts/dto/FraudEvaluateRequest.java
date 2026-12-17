package com.autolos.contracts.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.util.List;

public record FraudEvaluateRequest(
    @NotBlank String applicationId,
    @NotBlank String dealerId,
    String rooftopId,
    @NotBlank String primaryCustomerId,
    @NotBlank String primaryTaxId,
    String primaryEmail,
    String primaryPhone,
    String primaryPostalCode,
    List<CoApplicantFraudInput> coApplicants,
    @NotBlank String vin,
    BigDecimal submittedBookValue,
    BigDecimal factoryBaseBookValue,
    BigDecimal requestedLoanAmount,
    BigDecimal statedMonthlyIncome,
    BigDecimal verifiedMonthlyIncome,
    Integer creditScore
) {}
