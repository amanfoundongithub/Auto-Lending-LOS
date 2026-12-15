package com.autolos.contracts.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record DealerReserveCalculationRequest(
        @NotBlank String applicationId,
        @NotNull @Positive BigDecimal amountFinanced,
        @NotNull @Min(12) @Max(84) Integer termMonths,
        @NotNull @DecimalMin("0.00") @DecimalMax("35.00") BigDecimal baseTierBuyRate,
        @NotNull @PositiveOrZero Integer requestedMarkupBps,
        @NotNull @PositiveOrZero Integer discretionaryRateDiscountBps
) {}
