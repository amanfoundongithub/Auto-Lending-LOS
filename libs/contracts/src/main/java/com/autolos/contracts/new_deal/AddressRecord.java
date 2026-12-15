package com.autolos.contracts.new_deal;

public record AddressRecord(
    String addressLine1,
    String addressLine2,
    String city,
    String state,
    String country,
    String postalCode
) {}
