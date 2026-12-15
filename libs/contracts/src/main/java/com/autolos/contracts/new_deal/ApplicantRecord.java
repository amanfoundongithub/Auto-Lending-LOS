package com.autolos.contracts.new_deal;

import java.time.LocalDate;

public record ApplicantRecord(

    String firstName,

    String lastName,

    LocalDate dateOfBirth,

    String taxIdentifier,

    String email,

    String mobileNumber,

    AddressRecord currentAddress,

    EmploymentRecord employment

) {
}
