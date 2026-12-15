package com.autolos.contracts.events;

import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DecisionRenderedPayload(
        String applicationId,
        ApplicationStatus decisionStatus,
        CreditTier creditTier,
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
        java.util.List<CoApplicantCreditScore> coApplicantCreditScores,
        BigDecimal householdExposureAtDecision,
        String kycVerificationStatus
) {
        public DecisionRenderedPayload {
            coApplicantCreditScores = coApplicantCreditScores == null ? java.util.List.of() : java.util.List.copyOf(coApplicantCreditScores);
        }

        public DecisionRenderedPayload(
            String applicationId,
            ApplicationStatus decisionStatus,
            CreditTier creditTier,
            Integer creditScore,
            Integer primaryCreditScore,
            Integer coApplicantCreditScore,
            BigDecimal approvedAmount,
            BigDecimal buyRate,
            BigDecimal contractApr,
            BigDecimal ltvRatio,
            BigDecimal dtiRatio,
            BigDecimal ptiRatio,
            java.util.List<String> requiredStipulations,
            java.util.List<String> adverseActionReasons,
            CounterOfferDetails counterOffer,
            DealerReserveDetails dealerReserve,
            ComplianceCheckResult complianceCheckResult,
            Instant decidedAt) {
        this(applicationId, decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore,
                approvedAmount, buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio, requiredStipulations,
                adverseActionReasons, counterOffer, dealerReserve, complianceCheckResult, decidedAt, null, java.util.List.of());
        }

        public DecisionRenderedPayload(
            String applicationId,
            ApplicationStatus decisionStatus,
            CreditTier creditTier,
            Integer creditScore,
            Integer primaryCreditScore,
            Integer coApplicantCreditScore,
            BigDecimal approvedAmount,
            BigDecimal buyRate,
            BigDecimal contractApr,
            BigDecimal ltvRatio,
            BigDecimal dtiRatio,
            BigDecimal ptiRatio,
            java.util.List<String> requiredStipulations,
            java.util.List<String> adverseActionReasons,
            CounterOfferDetails counterOffer,
            DealerReserveDetails dealerReserve,
            ComplianceCheckResult complianceCheckResult,
            Instant decidedAt,
            String evaluatedScenarioId,
            java.util.List<CoApplicantCreditScore> coApplicantCreditScores) {
            this(applicationId, decisionStatus, creditTier, creditScore, primaryCreditScore,
                coApplicantCreditScore, approvedAmount, buyRate, contractApr, ltvRatio, dtiRatio,
                ptiRatio, requiredStipulations, adverseActionReasons, counterOffer, dealerReserve,
                complianceCheckResult, decidedAt, evaluatedScenarioId, coApplicantCreditScores, null, null);
        }

        public DecisionRenderedPayload(
            String applicationId,
            ApplicationStatus decisionStatus,
            CreditTier creditTier,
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
            Instant decidedAt) {
        this(applicationId, decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore,
                approvedAmount, buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio,
                requiredStipulations, adverseActionReasons, counterOffer, dealerReserve, null, decidedAt, null, java.util.List.of());
    }
}
