package com.autolos.contracts.new_deal;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ApplicantRecord(

    String firstName,

    String lastName,

    LocalDate dateOfBirth,

    String taxIdentifier,

    String email,

    String mobileNumber,

    AddressRecord currentAddress,

    EmploymentRecord employment,

    @NotNull @PositiveOrZero BigDecimal monthlyHousingExpense

) {

    /** Keeps the pre-housing-expense constructor source-compatible for existing clients. */
    public ApplicantRecord(
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String taxIdentifier,
        String email,
        String mobileNumber,
        AddressRecord currentAddress,
        EmploymentRecord employment) {
        this(firstName, lastName, dateOfBirth, taxIdentifier, email, mobileNumber,
            currentAddress, employment, null);
    }
}
