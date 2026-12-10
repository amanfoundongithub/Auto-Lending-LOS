package com.autolos.customer.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record CustomerRequest(@NotBlank String firstName, @NotBlank String lastName,
        @NotBlank @Email String email, @NotBlank String phoneNumber, @Past LocalDate dateOfBirth,
        String taxIdentifier, String addressLine1, String addressLine2, String city, String state,
        String postalCode, String country) {}
