package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Component
@Order(9)
@Slf4j
public class DecisionRenderingHandler implements UnderwritingHandler {

    private static final String INSURANCE_STIP = "PROOF_OF_FULL_COVERAGE_INSURANCE";
    private static final String DOWN_PAYMENT_STIP = "PROOF_OF_DOWN_PAYMENT_FUNDS";
    private static final String PAYSTUB_STIP = "PROOF_OF_INCOME_RECENT_PAYSTUB";

    @Override
    public void handle(UnderwritingContext context) {
        log.info("[DECISION RENDERING HANDLER] Rendering final decision...");

        ApplicationSubmittedPayload app = context.getApp();
        List<String> adverseReasons = context.getAdverseReasons();
        List<String> manualReviewReasons = context.getManualReviewReasons();

        ApplicationStatus status;
        BigDecimal approvedAmount;
        BigDecimal buyRate = context.getBuyRate();
        BigDecimal contractApr = context.getContractApr();
        CounterOfferDetails counterOffer = null;

        if (!adverseReasons.isEmpty()) {
            status = ApplicationStatus.DECIDED_DECLINED;
            approvedAmount = BigDecimal.ZERO;
            buyRate = BigDecimal.ZERO;
            contractApr = BigDecimal.ZERO;
        } else if (!manualReviewReasons.isEmpty()) {
            status = ApplicationStatus.PENDING_MANUAL_REVIEW;
            approvedAmount = context.getTotalFinanced();
            adverseReasons.addAll(manualReviewReasons);
            log.info("[MANUAL REVIEW ROUTED] AppId='{}', Triggers={}", app.applicationId(), manualReviewReasons);
        } else if (isEligibleForCounterOffer(context)) {
            status = ApplicationStatus.DECIDED_COUNTER_OFFER;
            BigDecimal maxAllowedAdvance = context.getCollateralBase()
                .multiply(context.getMaxLtvPolicy())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            counterOffer = buildCounterOffer(context, maxAllowedAdvance);
            approvedAmount = maxAllowedAdvance;
            addCounterOfferStips(context.getStips());
        } else {
            status = ApplicationStatus.DECIDED_APPROVED;
            approvedAmount = context.getTotalFinanced();
            addApprovalStips(context);
        }

        context.setTerminalDecision(new DecisionRenderedPayload(
            app.applicationId(),
            status,
            context.getTier(),
            context.getEffectiveScore(),
            context.getPrimaryScore(),
            context.getCoScore(),
            approvedAmount,
            buyRate,
            contractApr,
            context.getLtv(),
            context.getDti(),
            context.getPti(),
            List.copyOf(context.getStips()),
            List.copyOf(adverseReasons),
            counterOffer,
            context.getDealerReserve(),
            context.getCompliance(),
            Instant.now(),
            app.selectedDealScenarioId(),
            context.getCoApplicantCreditScores(),
            context.householdExposure(),
            context.kycStatus()
        ));
    }

    private boolean isEligibleForCounterOffer(UnderwritingContext context) {
        return context.getAdverseReasons().isEmpty()
            && context.getManualReviewReasons().isEmpty()
            && context.getLtv().compareTo(context.getMaxLtvPolicy()) > 0
            && !context.isHardLtvExceeded()
            && context.isCollateralEligible()
            && context.getEffectiveScore() >= 620
            && !context.isHardDtiExceeded();
    }

    private CounterOfferDetails buildCounterOffer(UnderwritingContext context, BigDecimal maxAllowedAdvance) {
        DealStructureDto dealStructure = context.getDealStructure();
        BigDecimal maxLtvPolicy = context.getMaxLtvPolicy();
        BigDecimal requiredExcess = context.getTotalFinanced().subtract(maxAllowedAdvance);
        BigDecimal currentDown = dealStructure.downPayment() != null ? dealStructure.downPayment() : BigDecimal.ZERO;
        BigDecimal requiredTotalDown = currentDown.add(requiredExcess);

        return new CounterOfferDetails(
            "CTR-OFR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
            dealStructure.requestedLoanAmount(),
            maxAllowedAdvance,
            currentDown,
            requiredTotalDown,
            requiredExcess,
            maxLtvPolicy,
            context.getLtv(),
            dealStructure.tenorMonths(),
            "LTV of " + context.getLtv() + "% exceeds policy ceiling of " + maxLtvPolicy
                + "%. Increase down payment by $" + requiredExcess + " to offset debt.",
            Instant.now().plus(7, ChronoUnit.DAYS)
        );
    }

    private void addCounterOfferStips(List<String> stips) {
        stips.add(INSURANCE_STIP);
        stips.add(DOWN_PAYMENT_STIP);
    }

    private void addApprovalStips(UnderwritingContext context) {
        List<String> stips = context.getStips();
        if (!stips.contains(INSURANCE_STIP)) {
            stips.add(INSURANCE_STIP);
        }
        boolean alreadyIncomeVerified = context.getIncomeSummary()
            .map(s -> s.assessmentStatus() != null
                && ("AUTO_VERIFIED".equals(s.assessmentStatus().name())
                || "UW_VERIFIED".equals(s.assessmentStatus().name())))
            .orElse(false);

        CreditTier tier = context.getTier();
        if (!alreadyIncomeVerified && (tier == CreditTier.NEAR_PRIME || tier == CreditTier.SUBPRIME)) {
            stips.add(PAYSTUB_STIP);
        }
    }
}
