package com.autolos.contracts.collateral;

import java.math.BigDecimal;

public record VehicleValuationRequest(
        String vin,
        String make,
        String model,
        int year,
        int mileage,
        String condition,
        BigDecimal purchasePrice
) {}