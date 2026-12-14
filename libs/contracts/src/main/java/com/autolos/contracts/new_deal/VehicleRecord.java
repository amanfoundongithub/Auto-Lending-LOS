package com.autolos.contracts.new_deal;

import java.math.BigDecimal;

public record VehicleRecord(
    String condition,
    String vehicleIdentifier,
    int year,
    String manufacturer,
    String model,
    String trim,
    BigDecimal odometerReading,
    String exteriorColor,
    BigDecimal msrp
) {}
