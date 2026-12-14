package com.autolos.application.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ConsentAuditDetails {

    private boolean creditPullConsentGranted;   // FCRA / CIC bureau pull permissible purpose
    private boolean eSignConsentGranted;        // E-Sign Act / IT Act electronic disclosure consent
    private boolean kycDataSharingGranted;      // DPDP / UIDAI / NSDL verification authorization
    private boolean privacyPolicyAccepted;

    private String disclosureVersion;           // e.g., "CONSENT-BUNDLE-2026.2"
    private String disclosureTextSha256;

    private Instant capturedAt;
    private String consentIpAddress;
    private String userAgent;
    private String captureChannel;              // DEALER_PORTAL_IN_PERSON, BORROWER_REMOTE_LINK, DMS_API
    private String capturedByUserId;

    List<ApplicantConsentEntry> applicantConsents = new ArrayList<>();

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ApplicantConsentEntry {
        private String customerId;                  // Primary or Co-Applicant CUST-... ID
        private String role;                        // PRIMARY, CO_APPLICANT
        private boolean creditPullAuthorized;
        private boolean eSignAuthorized;
        private String verificationMethod;          // CHECKBOX_IP, SMS_OTP, EMAIL_LINK
        private Instant authorizedAt;
        private String ipAddress;
    }

}
