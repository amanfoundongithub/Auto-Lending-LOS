package com.autolos.customer.model;

public record VerificationRequest(
    String verifiedBy,
    String verifyCustomerId,
    String verificationType
) {}
