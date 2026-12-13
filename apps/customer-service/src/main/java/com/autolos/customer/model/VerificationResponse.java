package com.autolos.customer.model;

public record VerificationResponse(
    String verifyCustomerId,
    String verificationType,
    boolean verificationResult,
    String storageKey
) {}
