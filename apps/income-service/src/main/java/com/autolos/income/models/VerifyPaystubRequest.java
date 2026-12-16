package com.autolos.income.models;

import com.autolos.contracts.enums.PayFrequency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VerifyPaystubRequest(

    @NotBlank
    String customerId,

    @NotBlank
    String applicantRole,

    String documentId,

    @NotBlank
    String employerName,

    @NotNull
    PayFrequency payFrequency,

    @NotNull
    @PastOrPresent
    LocalDate payPeriodStartDate,

    @NotNull
    @PastOrPresent
    LocalDate payPeriodEndDate,

    @NotNull
    @DecimalMin("0.01")
    BigDecimal periodBaseGross,

    @DecimalMin("0.00")
    BigDecimal periodVariableGross,

    @NotNull
    @DecimalMin("0.01")
    BigDecimal ytdGrossEarnings
) {}
