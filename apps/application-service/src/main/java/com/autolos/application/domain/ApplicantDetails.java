package com.autolos.application.domain;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ApplicantDetails {

    private String customerId;

    private String firstName;
    private String lastName;
    private String taxIdentifier;

    private LocalDate dateOfBirth;

    private String email;
    private String mobileNumber;

    private BigDecimal monthlyHousingPayment;

    private Address address;
    private Employment employment;

    @Getter
    @Setter
    @AllArgsConstructor
    @Builder
    public static class Address {
        private String addressLine1;
        private String addressLine2;
        private String city;
        private String state;
        private String country;
        private String postalCode;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @Builder
    public static class Employment {
        private String employmentStatus;
        private String employerName;
        private String employerPhone;
        private String designation;
        private int monthsOnJob;
        private BigDecimal statedGrossMonthlyIncome;
        private BigDecimal otherMonthlyIncome;
        private BigDecimal verifiedGrossMonthlyIncome;
    }

}
