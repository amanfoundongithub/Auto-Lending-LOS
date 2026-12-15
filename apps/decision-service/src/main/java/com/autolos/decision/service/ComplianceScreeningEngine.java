package com.autolos.decision.service;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ComplianceScreeningEngine {

    private static final Logger log = LoggerFactory.getLogger(ComplianceScreeningEngine.class);

    // Simulated OFAC SDN Sanctions watchlist (Full Name -> Program)
    private static final Set<String> SANCTIONED_ENTITIES = Set.of(
            "VIKTOR BOUT",
            "JOAQUIN GUZMAN",
            "DMITRY SHAMILOV",
            "REZA ZARRAB"
    );

    // High-risk commercial mail drops & freight forwarders
    private static final List<String> HIGH_RISK_ADDRESS_INDICATORS = List.of(
            "PO BOX",
            "P.O. BOX",
            "MAIL DROP",
            "UPS STORE",
            "FREIGHT FORWARDING",
            "SUITE PMB"
    );

    // Mock Death Master File SSNs
    private static final Set<String> DECEASED_TAX_IDS = Set.of(
            "666-00-1111",
            "999-99-9999"
    );

    public ComplianceCheckResult screen(ApplicantDto primary, List<ApplicantDto> coApplicants) {
        return screen(primary, coApplicants, null, List.of());
    }

    public ComplianceCheckResult screen(
            ApplicantDto primary,
            List<ApplicantDto> coApplicants,
            SubmissionApplicantDetails primaryDetails,
            List<SubmissionApplicantDetails> coApplicantDetails) {
        List<String> disqualifications = new ArrayList<>();
        List<String> mitigatingStips = new ArrayList<>();
        List<ApplicantDto> householdApplicants = new ArrayList<>();
        if (primary != null) householdApplicants.add(primary);
        if (coApplicants != null) householdApplicants.addAll(coApplicants);

        boolean ofacHit = false;
        String ofacDetails = null;

        // 1. OFAC SDN Sanction Check
        String primaryFullName = primary == null ? "UNKNOWN APPLICANT"
            : (primary.firstName() + " " + primary.lastName()).trim().toUpperCase();
        if (SANCTIONED_ENTITIES.contains(primaryFullName)) {
            ofacHit = true;
            ofacDetails = "PRIMARY_APPLICANT_MATCH: " + primaryFullName + " flagged on OFAC SDN Sanctions List";
            disqualifications.add("OFAC_SANCTION_VIOLATION: Applicant identified on active federal sanctions registry");
        }

        for (ApplicantDto coApplicant : coApplicants == null ? List.<ApplicantDto>of() : coApplicants) {
            if (coApplicant == null) continue;
            String coFullName = (coApplicant.firstName() + " " + coApplicant.lastName()).trim().toUpperCase();
            if (SANCTIONED_ENTITIES.contains(coFullName)) {
                ofacHit = true;
                ofacDetails = "CO_APPLICANT_MATCH: " + coFullName + " flagged on OFAC SDN Sanctions List";
                disqualifications.add("OFAC_SANCTION_VIOLATION: Co-applicant " + coFullName + " identified on active federal sanctions registry");
            }
        }

        // 2. SSN / Tax ID Deceased Check
        boolean deceasedHit = householdApplicants.stream()
            .map(ApplicantDto::taxId)
            .filter(taxId -> taxId != null && !taxId.isBlank())
            .anyMatch(DECEASED_TAX_IDS::contains);

        if (deceasedHit) {
            disqualifications.add("RED_FLAG_DECEASED_SSN: Tax ID recorded in Social Security Administration Death Records");
        }

        // 3. SSN Issuance Chronology
        boolean ssnIssuedPriorToDob = false;
        LocalDate ssnSystemLaunch = LocalDate.of(1936, 1, 1);
        if (primary != null && primary.dateOfBirth() != null && primary.dateOfBirth().isBefore(ssnSystemLaunch)) {
            ssnIssuedPriorToDob = true;
            disqualifications.add("RED_FLAG_SSN_CHRONOLOGY: Primary DOB predates national social security system");
        }

        // 4. High-Risk Address Screening
        boolean highRiskAddress = false;
        highRiskAddress = householdApplicants.stream().map(ApplicantDto::email)
            .filter(email -> email != null).anyMatch(email -> email.toLowerCase().contains("pobox"));
        List<SubmissionApplicantDetails> detailedApplicants = new ArrayList<>();
        if (primaryDetails != null) detailedApplicants.add(primaryDetails);
        if (coApplicantDetails != null) detailedApplicants.addAll(coApplicantDetails);
        if (detailedApplicants.stream().map(SubmissionApplicantDetails::address)
            .filter(address -> address != null)
            .map(address -> String.join(" ",
                nullToEmpty(address.addressLine1()), nullToEmpty(address.addressLine2()),
                nullToEmpty(address.city()), nullToEmpty(address.state())))
            .map(String::toUpperCase)
            .anyMatch(address -> HIGH_RISK_ADDRESS_INDICATORS.stream().anyMatch(address::contains))) {
            highRiskAddress = true;
        }

        // 5. Address Verification Mitigations
        boolean addressMismatch = householdApplicants.stream().map(ApplicantDto::employmentDurationMonths)
            .anyMatch(months -> months != null && months < 6);
        if (addressMismatch) {
            mitigatingStips.add("MANDATORY_RESIDENCE_PROOF_UTILITY_BILL");
        }
        if (highRiskAddress) {
            mitigatingStips.add("MANDATORY_PHYSICAL_ADDRESS_AFFIDAVIT");
            mitigatingStips.add("MANDATORY_GOVERNMENT_ID_VERIFICATION");
        }

        boolean passed = disqualifications.isEmpty();

        if (!passed) {
            log.error("[COMPLIANCE SCREENING FAILED] Primary='{}', Disqualifications={}", primaryFullName, disqualifications);
        } else {
            log.info("[COMPLIANCE SCREENING PASSED] Primary='{}', MitigatingStips={}", primaryFullName, mitigatingStips);
        }

        return new ComplianceCheckResult(
                passed,
                ofacHit,
                ofacDetails,
                deceasedHit,
                ssnIssuedPriorToDob,
                addressMismatch,
                highRiskAddress,
                mitigatingStips,
                disqualifications,
                Instant.now()
        );
    }

    public ComplianceCheckResult screen(ApplicantDto primary, ApplicantDto coApplicant) {
        return screen(primary, coApplicant == null ? List.of() : List.of(coApplicant));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
