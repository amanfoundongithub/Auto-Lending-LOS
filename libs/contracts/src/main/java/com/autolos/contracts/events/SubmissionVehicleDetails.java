package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

public record SubmissionVehicleDetails(
    String condition,
    String vin,
    int year,
    String manufacturer,
    String model,
    String trim,
    BigDecimal odometerMileage,
    String mileageUnit,
    String exteriorColor,
    BigDecimal msrp,
    BigDecimal verifiedBookValue,
    Instant valuationCapturedAt
) {}
