package com.autolos.customer.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class IdentityVerificationDetails {

    private static final Duration DEFAULT_VALIDITY = Duration.ofDays(180);

    // Verified by and timestamp verification
    private String verifiedBy;
    private Instant verifiedTimestamp;

    // Verification type and associated document and result
    private String verificationType;
    private boolean verificationResult = false;
    private String storageKey = "";

    // Successful checks are reusable until their expiration time.
    private Instant expiresAt;

    /** Backward-compatible constructor used by verification completion events. */
    public IdentityVerificationDetails(
        String verifiedBy,
        Instant verifiedTimestamp,
        String verificationType,
        boolean verificationResult,
        String storageKey) {
        this(verifiedBy, verifiedTimestamp, verificationType, verificationResult, storageKey,
            verificationResult && verifiedTimestamp != null
                ? verifiedTimestamp.plus(DEFAULT_VALIDITY)
                : null);
    }

    public boolean isValidAt(Instant now) {
        return verificationResult
            && verifiedTimestamp != null
            && !verifiedTimestamp.isAfter(now)
            && expiresAt != null
            && expiresAt.isAfter(now);
    }

}
