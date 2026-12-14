package com.autolos.application.domain;

import lombok.*;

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

    private float odometerMileage;
    private String mileageUnit;

    private String exteriorColor;
    private float msrp;

    private float verifiedBookValue;

    private Instant valuationCapturedAt;

}
