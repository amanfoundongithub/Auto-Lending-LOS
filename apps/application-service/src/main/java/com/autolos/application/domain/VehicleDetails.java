package com.autolos.application.domain;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VehicleDetails {

    private String condition;
    private String vin;

    private int year;
    private String manufacturer;
    private String model;
    private String trim;

    private BigDecimal odometerMileage;
    private String mileageUnit;

    private String exteriorColor;
    private BigDecimal msrp;

    private BigDecimal verifiedBookValue;

    private Instant valuationCapturedAt;

}
