package com.autolos.application.domain;

import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveDetails;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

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
        Instant decidedAt
) {
        public UnderwritingSnapshot(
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
            Instant decidedAt) {
        this(decisionStatus, creditTier, creditScore, primaryCreditScore, coApplicantCreditScore,
                approvedAmount, buyRate, contractApr, ltvRatio, dtiRatio, ptiRatio,
                requiredStipulations, adverseActionReasons, counterOffer, dealerReserve, null, decidedAt);
    }
}