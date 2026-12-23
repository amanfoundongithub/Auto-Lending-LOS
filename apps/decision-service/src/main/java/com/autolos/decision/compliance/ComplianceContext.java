package com.autolos.decision.compliance;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Getter
@Setter
public class ComplianceContext {
    // Inputs (immutable references)
    private final ApplicantDto primary;
    private final List<ApplicantDto> coApplicants;
    private final List<ApplicantDto> householdApplicants;
    private final List<SubmissionApplicantDetails> detailedApplicants;
    private final String primaryFullName;

    // Accumulated flags & details
    private boolean ofacHit;
    private String ofacDetails;
    private boolean deceasedHit;
    private boolean ssnIssuedPriorToDob;
    private boolean highRiskAddress;
    private boolean addressMismatch;

    private ComplianceCheckResult result;

    private final List<String> disqualifications = new ArrayList<>();
    private final List<String> mitigatingStips = new ArrayList<>();

    public ComplianceContext(
        ApplicantDto primary,
        List<ApplicantDto> coApplicants,
        SubmissionApplicantDetails primaryDetails,
        List<SubmissionApplicantDetails> coApplicantDetails) {

        this.primary = primary;
        this.coApplicants = coApplicants == null ? List.of() : List.copyOf(coApplicants);

        List<ApplicantDto> household = new ArrayList<>();
        if (primary != null) {
            household.add(primary);
        }
        household.addAll(this.coApplicants);
        this.householdApplicants = Collections.unmodifiableList(household);

        List<SubmissionApplicantDetails> details = new ArrayList<>();
        if (primaryDetails != null) {
            details.add(primaryDetails);
        }
        if (coApplicantDetails != null) {
            details.addAll(coApplicantDetails);
        }
        this.detailedApplicants = Collections.unmodifiableList(details);

        this.primaryFullName = primary == null
            ? "UNKNOWN APPLICANT"
            : (nullToEmpty(primary.firstName()) + " " + nullToEmpty(primary.lastName())).trim().toUpperCase();
    }


    // --- State Mutators & Getters ---

    public void markOfacHit(String details) {
        this.ofacHit = true;
        this.ofacDetails = details;
    }

    public void addDisqualification(String reason) {
        this.disqualifications.add(reason);
    }

    public void addMitigatingStip(String stipulation) {
        this.mitigatingStips.add(stipulation);
    }

    public List<String> getDisqualifications() {
        return Collections.unmodifiableList(disqualifications);
    }

    public List<String> getMitigatingStips() {
        return Collections.unmodifiableList(mitigatingStips);
    }

    // --- Final Result Builder ---

    public ComplianceCheckResult toResult() {
        boolean passed = disqualifications.isEmpty();
        return new ComplianceCheckResult(
            passed,
            ofacHit,
            ofacDetails,
            deceasedHit,
            ssnIssuedPriorToDob,
            addressMismatch,
            highRiskAddress,
            List.copyOf(mitigatingStips),
            List.copyOf(disqualifications),
            Instant.now()
        );
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
