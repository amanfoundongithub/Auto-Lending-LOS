package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SubmissionApplicantDetails(
    String customerId,
    String firstName,
    String lastName,
    LocalDate dateOfBirth,
    String taxIdentifier,
    String email,
    String mobileNumber,
    BigDecimal monthlyHousingPayment,
    Address address,
    Employment employment
) {
    public record Address(
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String country,
        String postalCode
    ) {}

    public record Employment(
        String employmentStatus,
        String employerName,
        String employerPhone,
        String designation,
        int monthsOnJob,
        BigDecimal statedGrossMonthlyIncome,
        BigDecimal otherMonthlyIncome,
        BigDecimal verifiedGrossMonthlyIncome
    ) {}
}
