package com.autolos.contracts.collateral;

import java.math.BigDecimal;
import java.util.List;

public record VehicleValuationResponse(
        String vin,
        BigDecimal wholesaleValue,
        BigDecimal retailValue,
        BigDecimal suggestedLtvLimit,
        boolean eligibleForFinancing,
        List<String> knockoutReasons
) {}