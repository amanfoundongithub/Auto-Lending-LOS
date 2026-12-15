package com.autolos.application.domain;

import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.PolicyOverrideRecord;
import com.autolos.contracts.events.CoApplicantCreditScore;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record UnderwritingSnapshot(
    String decisionStatus,
    String creditTier,
    Integer creditScore,
    Integer primaryCreditScore,
    Integer coApplicantCreditScore,
    BigDecimal approvedAmount,
    BigDecimal buyRate,
    BigDecimal contractApr,
    BigDecimal ltvRatio,
    BigDecimal dtiRatio,
    BigDecimal ptiRatio,
    List<String> requiredStipulations,
    List<String> adverseActionReasons,
    CounterOfferDetails counterOffer,
    DealerReserveDetails dealerReserve,
    ComplianceCheckResult complianceCheckResult,
    Instant decidedAt,
    String evaluatedScenarioId,
    Map<String, Integer> coApplicantCreditScores,
    List<CoApplicantCreditScore> coApplicantCreditScoreDetails,
    String decisionSource,
    String decidedByUserId,
    Integer approvedTermMonths,
    BigDecimal approvedMonthlyPayment,
    BigDecimal householdExposureAtDecision,
    String kycVerificationStatus,
    List<PolicyOverrideRecord> policyOverrides
) {
    public UnderwritingSnapshot {
        requiredStipulations = requiredStipulations == null ? List.of() : List.copyOf(requiredStipulations);
        adverseActionReasons = adverseActionReasons == null ? List.of() : List.copyOf(adverseActionReasons);
        coApplicantCreditScores = coApplicantCreditScores == null ? Map.of() : Map.copyOf(coApplicantCreditScores);
        coApplicantCreditScoreDetails = coApplicantCreditScoreDetails == null
            ? List.of() : List.copyOf(coApplicantCreditScoreDetails);
        policyOverrides = policyOverrides == null ? List.of() : List.copyOf(policyOverrides);
    }

    /** Compatibility constructor for the former flattened score-list snapshot. */
    public UnderwritingSnapshot(
        String decisionStatus, String creditTier, Integer creditScore, Integer primaryCreditScore,
        Integer coApplicantCreditScore, BigDecimal approvedAmount, BigDecimal buyRate, BigDecimal contractApr,
        BigDecimal ltvRatio, BigDecimal dtiRatio, BigDecimal ptiRatio, List<String> requiredStipulations,
        List<String> adverseActionReasons, CounterOfferDetails counterOffer, DealerReserveDetails dealerReserve,
        ComplianceCheckResult complianceCheckResult, Instant decidedAt, String evaluatedScenarioId,
        List<CoApplicantCreditScore> coApplicantCreditScoreDetails) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore, approvedAmount,
            buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations, adverseActionReasons,
            counterOffer, dealerReserve, complianceCheckResult, decidedAt, evaluatedScenarioId,
            scoreMap(coApplicantCreditScoreDetails), coApplicantCreditScoreDetails,
            null, null, null, null, null, null, List.of());
    }

    public UnderwritingSnapshot(
        String decisionStatus, String creditTier, Integer creditScore, Integer primaryCreditScore,
        Integer coApplicantCreditScore, BigDecimal approvedAmount, BigDecimal buyRate, BigDecimal contractApr,
        BigDecimal ltvRatio, BigDecimal dtiRatio, BigDecimal ptiRatio, List<String> requiredStipulations,
        List<String> adverseActionReasons, CounterOfferDetails counterOffer, DealerReserveDetails dealerReserve,
        ComplianceCheckResult complianceCheckResult, Instant decidedAt, String evaluatedScenarioId,
        List<CoApplicantCreditScore> coApplicantCreditScoreDetails, String decisionSource, String decidedByUserId,
        Integer approvedTermMonths, BigDecimal approvedMonthlyPayment, BigDecimal householdExposureAtDecision,
        String kycVerificationStatus, List<PolicyOverrideRecord> policyOverrides) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore, approvedAmount,
            buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations, adverseActionReasons,
            counterOffer, dealerReserve, complianceCheckResult, decidedAt, evaluatedScenarioId,
            scoreMap(coApplicantCreditScoreDetails), coApplicantCreditScoreDetails, decisionSource, decidedByUserId,
            approvedTermMonths, approvedMonthlyPayment, householdExposureAtDecision, kycVerificationStatus,
            policyOverrides);
    }

    /** Compatibility constructor for the earlier underwriting record's map-shaped scores. */
    public UnderwritingSnapshot(
        String decisionStatus, String creditTier, Integer creditScore, Integer primaryCreditScore,
        Integer coApplicantCreditScore, BigDecimal approvedAmount, BigDecimal buyRate, BigDecimal contractApr,
        BigDecimal ltvRatio, BigDecimal dtiRatio, BigDecimal ptiRatio, List<String> requiredStipulations,
        List<String> adverseActionReasons, CounterOfferDetails counterOffer, DealerReserveDetails dealerReserve,
        ComplianceCheckResult complianceCheckResult, Instant decidedAt, String evaluatedScenarioId,
        Map<String, Integer> coApplicantCreditScores) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore, approvedAmount,
            buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations, adverseActionReasons,
            counterOffer, dealerReserve, complianceCheckResult, decidedAt, evaluatedScenarioId,
            coApplicantCreditScores, List.of(), null, null, null, null, null, null, List.of());
    }

    public UnderwritingSnapshot(
        String decisionStatus, String creditTier, Integer creditScore, Integer primaryCreditScore,
        Integer coApplicantCreditScore, BigDecimal approvedAmount, BigDecimal buyRate, BigDecimal contractApr,
        BigDecimal ltvRatio, BigDecimal dtiRatio, BigDecimal ptiRatio, List<String> requiredStipulations,
        List<String> adverseActionReasons, CounterOfferDetails counterOffer, DealerReserveDetails dealerReserve,
        ComplianceCheckResult complianceCheckResult, Instant decidedAt, String evaluatedScenarioId,
        Map<String, Integer> coApplicantCreditScores,
        List<CoApplicantCreditScore> coApplicantCreditScoreDetails) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore, approvedAmount,
            buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations, adverseActionReasons,
            counterOffer, dealerReserve, complianceCheckResult, decidedAt, evaluatedScenarioId,
            coApplicantCreditScores, coApplicantCreditScoreDetails, null, null, null, null, null, null, List.of());
    }

    public UnderwritingSnapshot(
        String decisionStatus, String creditTier, Integer creditScore, Integer primaryCreditScore,
        Integer coApplicantCreditScore, BigDecimal approvedAmount, BigDecimal buyRate, BigDecimal contractApr,
        BigDecimal ltvRatio, BigDecimal dtiRatio, BigDecimal ptiRatio, List<String> requiredStipulations,
        List<String> adverseActionReasons, CounterOfferDetails counterOffer, DealerReserveDetails dealerReserve,
        ComplianceCheckResult complianceCheckResult, Instant decidedAt) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore, approvedAmount,
            buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations, adverseActionReasons,
            counterOffer, dealerReserve, complianceCheckResult, decidedAt, null, Map.of(), List.of(),
            null, null, null, null, null, null, List.of());
    }

    public UnderwritingSnapshot(
        String decisionStatus, String creditTier, Integer creditScore, Integer primaryCreditScore,
        Integer coApplicantCreditScore, BigDecimal approvedAmount, BigDecimal buyRate, BigDecimal contractApr,
        BigDecimal ltvRatio, BigDecimal dtiRatio, BigDecimal ptiRatio, List<String> requiredStipulations,
        List<String> adverseActionReasons, CounterOfferDetails counterOffer, DealerReserveDetails dealerReserve,
        Instant decidedAt) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore, approvedAmount,
            buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations, adverseActionReasons,
            counterOffer, dealerReserve, null, decidedAt, null, Map.of(), List.of(),
            null, null, null, null, null, null, List.of());
    }

    private static Map<String, Integer> scoreMap(List<CoApplicantCreditScore> scores) {
        if (scores == null || scores.isEmpty()) return Map.of();
        Map<String, Integer> result = new LinkedHashMap<>();
        for (CoApplicantCreditScore score : scores) {
            if (score.creditScore() == null) continue;
            String key = score.customerId() != null && !score.customerId().isBlank()
                ? score.customerId() : (score.firstName() + " " + score.lastName()).trim();
            result.put(key, score.creditScore());
        }
        return result;
    }
}
