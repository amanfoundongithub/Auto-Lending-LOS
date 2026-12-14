package com.autolos.contracts.new_deal;

public record VehicleRecord(
    String condition,
    String vehicleIdentifier,
    int year,
    String manufacturer,
    String model,
    String trim,
    float odometerReading,
    String exteriorColor,
    float msrp
) {}
