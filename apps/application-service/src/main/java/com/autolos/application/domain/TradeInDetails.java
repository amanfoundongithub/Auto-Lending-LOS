package com.autolos.application.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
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
