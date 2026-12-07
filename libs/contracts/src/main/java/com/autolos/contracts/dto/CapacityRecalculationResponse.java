package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record CapacityRecalculationResponse(
        BigDecimal revisedGrossHouseholdIncome,
        BigDecimal revisedDti,
        BigDecimal revisedPti,
        boolean hardDtiExceeded,      // > 50.00%
        boolean borderlineDtiExceeded // > 45.00%
) {}