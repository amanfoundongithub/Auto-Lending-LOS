package com.autolos.application.domain;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TradeInDetails {

    private String vehicleIdentifier;
    private int year;
    private String manufacturer;
    private String model;
    private float odometerMileage;
    private float allowanceAmount;
    private float payoffAmount;
    private String lienholderName;

}
