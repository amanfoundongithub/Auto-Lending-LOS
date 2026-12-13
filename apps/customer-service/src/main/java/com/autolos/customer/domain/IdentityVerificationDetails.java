package com.autolos.customer.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
public class IdentityVerificationDetails {

    // Verified by and timestamp verification
    private String verifiedBy;
    private Instant verifiedTimestamp;

    // Verification type and associated document and result
    private String verificationType;
    private boolean verificationResult = false;
    private String storageKey = "";

}
