package com.autolos.application.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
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
