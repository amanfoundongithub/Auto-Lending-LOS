package com.autolos.contracts.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CoApplicantFraudInput(
    @NotBlank String customerId,
    @NotBlank String taxId,
    String email,
    String phone,
    String postalCode,
    BigDecimal statedMonthlyIncome,
    BigDecimal verifiedMonthlyIncome,
    Integer creditScore
) {}
