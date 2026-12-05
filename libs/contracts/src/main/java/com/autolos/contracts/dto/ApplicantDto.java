package com.autolos.contracts.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ApplicantDto(
    String customerId, // Null on initial submission if unregistered
    @NotBlank(message = "First name is mandatory") String firstName,
    @NotBlank(message = "Last name is mandatory") String lastName,
    @Past(message = "Date of birth must be in the past")
    @NotNull LocalDate dateOfBirth,
    @NotBlank(message = "Tax ID / SSN / PAN is required") String taxId,
    @Email(message = "Email must be valid")
    @NotBlank String email,
    @NotBlank(message = "Phone number is required") String phoneNumber,
    @NotNull
    @PositiveOrZero BigDecimal monthlyGrossIncome,
    @NotNull
    @PositiveOrZero BigDecimal monthlyHousingExpense,
    String employerName,
    Integer employmentDurationMonths
) {}