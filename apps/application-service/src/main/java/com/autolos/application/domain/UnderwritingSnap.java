package com.autolos.application.domain;

import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.PolicyOverrideRecord;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record UnderwritingSnap(
    // 1. Decision Outcome & Provenance
    String decisionStatus,              // APPROVED, CONDITIONAL, DECLINED, COUNTER_OFFER, MANUAL_REVIEW
    String decisionSource,              // AUTO_ENGINE, MANUAL_UNDERWRITER, CAPACITY_RECALCULATION
    String decidedByUserId,             // "SYSTEM" or underwriter userId
    String evaluatedScenarioId,         // Links back to LoanApplication.selectedDealScenarioId

    // 2. Credit & Bureau Scores
    String creditTier,
    Integer creditScore,                // Effective underwriting score used for tiering
    Integer primaryCreditScore,
    Map<String, Integer> coApplicantCreditScores, // customerId -> FICO/CIBIL score

    // 3. Approved Terms & Pricing
    BigDecimal approvedAmount,
    Integer approvedTermMonths,
    BigDecimal approvedMonthlyPayment,
    BigDecimal buyRate,
    BigDecimal contractApr,

    // 4. Risk Ratios & Exposure Snapshot
    BigDecimal ltvRatio,
    BigDecimal dtiRatio,
    BigDecimal ptiRatio,
    BigDecimal householdExposureAtDecision, // Direct + linked relationship exposure at decision time

    // 5. Conditions, Compliance & Overrides
    String kycVerificationStatus,       // VERIFIED, PARTIAL, MISMATCH
    List<String> requiredStipulations,
    List<String> adverseActionReasons,
    List<PolicyOverrideRecord> policyOverrides,
    CounterOfferDetails counterOffer,
    DealerReserveDetails dealerReserve,
    ComplianceCheckResult complianceCheckResult,

    Instant decidedAt
) {
    public UnderwritingSnap {
        coApplicantCreditScores = coApplicantCreditScores == null ? Map.of() : Map.copyOf(coApplicantCreditScores);
        requiredStipulations = requiredStipulations == null ? List.of() : List.copyOf(requiredStipulations);
        adverseActionReasons = adverseActionReasons == null ? List.of() : List.copyOf(adverseActionReasons);
        policyOverrides = policyOverrides == null ? List.of() : List.copyOf(policyOverrides);
    }
}
