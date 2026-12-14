package com.autolos.application.domain;

import lombok.*;

import java.math.BigDecimal;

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
    private BigDecimal odometerMileage;
    private BigDecimal allowanceAmount;
    private BigDecimal payoffAmount;
    private String lienholderName;

}
