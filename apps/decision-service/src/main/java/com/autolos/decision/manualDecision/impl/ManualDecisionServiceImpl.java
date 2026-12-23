package com.autolos.decision.manualDecision.impl;

import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.decision.dealerReserve.DealerReserveService;
import com.autolos.decision.manualDecision.ManualDecisionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ManualDecisionServiceImpl implements ManualDecisionService {

    private final DealerReserveService dealerReserveService;

    @Override
    public DecisionRenderedPayload apply(DecisionRenderedPayload currentSnapshot, String dealerId, int tenor, BigDecimal requestedMarkup, ManualUnderwritingDecisionRequest request) {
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

        DealerReserveDetails freshReserve = dealerReserveService.calculateDealerReserve(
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
            List.of(),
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

}
