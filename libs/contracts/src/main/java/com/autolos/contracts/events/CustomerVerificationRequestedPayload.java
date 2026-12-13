package com.autolos.contracts.events;

public record CustomerVerificationRequestedPayload(
    String verifiedBy,
    String verifyCustomerId,
    String verificationType,
    String fileName,
    String contentType,
    byte[] fileBytes
) {}
