package com.autolos.contracts.collateral;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record VehicleValuationRequest(

        @NotBlank(message = "VIN is required")
        @Size(min = 11, max = 17, message = "VIN must be between 11 to 17 characters long.")
        String vin,

        @NotBlank(message = "Make is required")
        String make,

        @NotBlank(message = "Model is required")
        String model,

        @NotNull(message = "Year is required")
        @Min(value = 1980, message = "The year must be after 1980")
        Integer year,

        @NotNull(message = "Mileage is required")
        @PositiveOrZero(message = "Mileage cannot be negative")
        Integer mileage,

        @NotBlank(message = "Condition is required")
        String condition,

        @NotNull(message = "Purchase price is required")
        @DecimalMin(value = "0.01", message = "Purchase price must be greater than zero")
        BigDecimal purchasePrice,

        @NotNull(message = "Loan term months is required.")
        @PositiveOrZero(message = "The value must be positive")
        @Min(12)
        @Max(84)
        int loanTermMonths

) {}
