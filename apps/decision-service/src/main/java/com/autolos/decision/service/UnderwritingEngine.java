package com.autolos.decision.service;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.decision.client.*;
import com.autolos.decision.utils.BpsUtility;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UnderwritingEngine {

    // External service clients for other microservices
    private final DealerServiceClient     dealerServiceClient;

    public DecisionRenderedPayload applyManualDecision(
        DecisionRenderedPayload currentSnapshot,
        String dealerId,
        int tenor,
        BigDecimal requestedMarkup,
        ManualUnderwritingDecisionRequest request) {

        if ("DECLINE".equalsIgnoreCase(request.action())) {
            List<String> reasons = (request.adverseReasonsIfDeclined() != null && !request.adverseReasonsIfDeclined().isEmpty())
                ? request.adverseReasonsIfDeclined()
                : List.of("UNDERWRITER_DISCRETIONARY_DECLINE: Does not meet portfolio risk appetite");

            return new DecisionRenderedPayload(
                currentSnapshot.applicationId(),
                ApplicationStatus.DECIDED_DECLINED,
                currentSnapshot.creditTier(),
                currentSnapshot.creditScore(),
                currentSnapshot.primaryCreditScore(),
                currentSnapshot.coApplicantCreditScore(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                currentSnapshot.ltvRatio(),
                currentSnapshot.dtiRatio(),
                currentSnapshot.ptiRatio(),
                List.of(),
                reasons,
                null,
                null,
                currentSnapshot.complianceCheckResult(),
                Instant.now(),
                currentSnapshot.evaluatedScenarioId(),
                currentSnapshot.coApplicantCreditScores(),
                currentSnapshot.householdExposureAtDecision(),
                currentSnapshot.kycVerificationStatus()
            );
        }

        // Action: APPROVE_WITH_EXCEPTION
        BigDecimal finalApprovedAmount = request.approvedAmountOverride() != null
            ? request.approvedAmountOverride()
            : currentSnapshot.approvedAmount();

        BigDecimal rateDiscount = request.discretionaryRateDiscountBps() != null
            ? request.discretionaryRateDiscountBps()
            : BigDecimal.ZERO;

        DealerReserveDetails freshReserve = calculateDealerReserve(
            currentSnapshot.applicationId(),
            dealerId,
            currentSnapshot.creditTier(),
            tenor,
            finalApprovedAmount,
            requestedMarkup,
            rateDiscount
        );

        List<String> combinedStips = new ArrayList<>(currentSnapshot.requiredStipulations() != null ? currentSnapshot.requiredStipulations() : List.of());
        if (request.customStipulationsToAdd() != null) {
            for (String s : request.customStipulationsToAdd()) {
                if (!combinedStips.contains(s)) {
                    combinedStips.add(s);
                }
            }
        }

        return new DecisionRenderedPayload(
            currentSnapshot.applicationId(),
            ApplicationStatus.DECIDED_APPROVED,
            currentSnapshot.creditTier(),
            currentSnapshot.creditScore(),
            currentSnapshot.primaryCreditScore(),
            currentSnapshot.coApplicantCreditScore(),
            finalApprovedAmount,
            freshReserve.finalBuyRate(),
            freshReserve.contractApr(),
            currentSnapshot.ltvRatio(),
            currentSnapshot.dtiRatio(),
            currentSnapshot.ptiRatio(),
            combinedStips,
            List.of(), // cleared adverse reasons upon override
            null,
            freshReserve,
            currentSnapshot.complianceCheckResult(),
            Instant.now(),
            currentSnapshot.evaluatedScenarioId(),
            currentSnapshot.coApplicantCreditScores(),
            currentSnapshot.householdExposureAtDecision(),
            currentSnapshot.kycVerificationStatus()
        );
    }

    public BigDecimal determineBuyRate(CreditTier tier) {
        return switch (tier) {
            case SUPER_PRIME -> BigDecimal.valueOf(5.49);
            case PRIME -> BigDecimal.valueOf(6.99);
            case NEAR_PRIME -> BigDecimal.valueOf(9.49);
            default -> BigDecimal.valueOf(13.99);
        };
    }

    public DealerReserveDetails calculateDealerReserve(
        String applicationId,
        String dealerId,
        CreditTier tier,
        int tenor,
        BigDecimal principal,
        BigDecimal requestedMarkup,
        BigDecimal discretionaryDiscount) {

        int requestedMarkupBps = BpsUtility.toBasisPoints(requestedMarkup);
        int discountBps = BpsUtility.toBasisPoints(discretionaryDiscount);
        DealerReserveCalculationRequest request = new DealerReserveCalculationRequest(
            applicationId,
            principal,
            tenor,
            determineBuyRate(tier),
            requestedMarkupBps,
            discountBps
        );
        Optional<DealerReserveDetails> reserve = dealerServiceClient.getDealerReserve(dealerId, request);
        if (reserve.isEmpty()) {
            throw new IllegalStateException("Dealer service returned an empty reserve calculation");
        }
        return reserve.get();
    }

    private int toBasisPoints(BigDecimal rate) {
        return (rate == null ? BigDecimal.ZERO : rate.max(BigDecimal.ZERO))
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .intValueExact();
    }


}
