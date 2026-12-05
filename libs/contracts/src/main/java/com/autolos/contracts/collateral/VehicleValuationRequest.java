package com.autolos.contracts.collateral;

import java.math.BigDecimal;

public record VehicleValuationRequest(
        String vin,
        String make,
        String model,
        Integer year,
        Integer mileage,
        String condition,
        BigDecimal purchasePrice
) {}