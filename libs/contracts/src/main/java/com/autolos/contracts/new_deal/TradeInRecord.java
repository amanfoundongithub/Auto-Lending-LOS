package com.autolos.contracts.new_deal;

public record TradeInRecord(
    String vehicleIdentifier,
    int year,
    String manufacturer,
    String model,
    float odometerMileage,
    float allowanceAmount,
    float payoffAmount,
    String lienholderName
) {}
