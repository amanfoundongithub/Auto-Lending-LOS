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
        Instant decidedAt
) {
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
                requiredStipulations, adverseActionReasons, counterOffer, dealerReserve, null, decidedAt);
    }
}