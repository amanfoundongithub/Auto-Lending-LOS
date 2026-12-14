package com.autolos.contracts.new_deal;

import java.math.BigDecimal;

public record TradeInRecord(
    String vehicleIdentifier,
    int year,
    String manufacturer,
    String model,
    BigDecimal odometerMileage,
    BigDecimal allowanceAmount,
    BigDecimal payoffAmount,
    String lienholderName
) {}
