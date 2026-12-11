package com.autolos.customer.model;

import com.autolos.customer.domain.Address;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

/**
 * Customer creation request for creating new customer
 *
 * @param firstName
 * @param lastName
 * @param email
 * @param phoneNumber
 * @param dateOfBirth
 * @param taxIdentifier
 * @param address
 */
public record CustomerRequest(
    @NotBlank String firstName,
    @NotBlank String lastName,
    @NotBlank @Email String email,
    @NotBlank String phoneNumber,
    @Past LocalDate dateOfBirth,
    String taxIdentifier,
    Address address
) {}
