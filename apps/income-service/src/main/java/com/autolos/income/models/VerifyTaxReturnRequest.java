package com.autolos.income.models;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record VerifyTaxReturnRequest(

    @NotBlank
    String customerId,

    @NotBlank
    String applicantRole,

    String documentId,

    @NotBlank
    String businessName,

    @NotNull
    @Min(2000)
    @Max(2100)
    Integer mostRecentTaxYear,

    @NotNull
    BigDecimal mostRecentYearNetIncome,

    @DecimalMin("0.00")
    BigDecimal mostRecentYearDepreciationAddBack,

    @NotNull
    @Min(2000)
    @Max(2100)
    Integer priorTaxYear,

    @NotNull
    BigDecimal priorYearNetIncome,

    @DecimalMin("0.00")
    BigDecimal priorYearDepreciationAddBack
) {

    public BigDecimal safeRecentDepreciation() {
        return mostRecentYearDepreciationAddBack != null ? mostRecentYearDepreciationAddBack : BigDecimal.ZERO;
    }

    public BigDecimal safePriorDepreciation() {
        return priorYearDepreciationAddBack != null ? priorYearDepreciationAddBack : BigDecimal.ZERO;
    }

}
