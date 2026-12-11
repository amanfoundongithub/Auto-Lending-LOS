package com.autolos.customer.domain;

/**
 * Address record for storing the address.
 *
 * @param addressLine1
 * @param addressLine2
 * @param city
 * @param state
 * @param country
 * @param postalCode
 */
public record Address(
    String addressLine1,
    String addressLine2,
    String city,
    String state,
    String country,
    String postalCode
) {}
