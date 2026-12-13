package com.autolos.contracts.events;

public record CustomerVerificationCompletedPayload(
    String verifyCustomerId,
    String verifiedBy,
    String verificationType,
    boolean verificationResult,
    String storageKey
) {}
