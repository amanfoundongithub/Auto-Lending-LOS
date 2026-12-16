package com.autolos.income.models;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AnalyzeBankCashflowRequest(

    @NotBlank
    String customerId,

    @NotBlank
    String applicantRole,

    String documentId,

    @NotBlank
    String bankInstitutionName,

    @NotBlank
    String accountLastFour,

    @Min(1)
    @Max(12)
    int monthsCovered,

    @Min(0)
    int nsfOverdraftCount,

    @NotEmpty
    @Valid
    List<BankTransactionItem> transactions

) {

    public record BankTransactionItem(
        @NotNull
        LocalDate transactionDate,

        @NotBlank
        String description,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal amount,

        @NotBlank String direction,
        @NotBlank String category
    ) {}
}
