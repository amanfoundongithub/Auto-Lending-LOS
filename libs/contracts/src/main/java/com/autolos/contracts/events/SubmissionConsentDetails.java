package com.autolos.contracts.events;

import java.time.Instant;
import java.util.List;

public record SubmissionConsentDetails(
    boolean creditPullConsentGranted,
    boolean eSignConsentGranted,
    boolean kycDataSharingGranted,
    boolean privacyPolicyAccepted,
    String disclosureVersion,
    String disclosureTextSha256,
    Instant capturedAt,
    String consentIpAddress,
    String userAgent,
    String captureChannel,
    String capturedByUserId,
    List<ApplicantConsent> applicantConsents
) {
    public SubmissionConsentDetails {
        applicantConsents = applicantConsents == null ? List.of() : List.copyOf(applicantConsents);
    }

    public record ApplicantConsent(
        String customerId,
        String role,
        boolean creditPullAuthorized,
        boolean eSignAuthorized,
        String verificationMethod,
        Instant authorizedAt,
        String ipAddress
    ) {}
}
