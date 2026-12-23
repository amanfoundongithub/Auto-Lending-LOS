package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Order(8)
@Slf4j
public class PolicyHandler implements UnderwritingHandler {

    private static final BigDecimal HARD_LTV_LIMIT = BigDecimal.valueOf(135.00);
    private static final BigDecimal HARD_DTI_LIMIT = BigDecimal.valueOf(50.00);
    private static final BigDecimal SOFT_DTI_LIMIT = BigDecimal.valueOf(45.00);
    private static final BigDecimal SOFT_PTI_LIMIT = BigDecimal.valueOf(15.00);
    private static final BigDecimal HIGH_EXPOSURE_LIMIT = BigDecimal.valueOf(50000.00);
    private static final BigDecimal INCOME_VARIANCE_LIMIT = BigDecimal.valueOf(10.00);
    private static final int MIN_CREDIT_SCORE = 600;

    @Override
    public void handle(UnderwritingContext context) {
        log.info("[POLICY HANDLER] Evaluating policy ceilings and review triggers...");

        BigDecimal maxLtvPolicy = resolveMaxLtvPolicy(context.getTier());
        boolean hardLtvExceeded = context.getLtv().compareTo(HARD_LTV_LIMIT) > 0;
        boolean hardDtiExceeded = context.getDti().compareTo(HARD_DTI_LIMIT) > 0;
        boolean creditScoreTooLow = context.getEffectiveScore() < MIN_CREDIT_SCORE;

        context.setMaxLtvPolicy(maxLtvPolicy);
        context.setHardLtvExceeded(hardLtvExceeded);
        context.setHardDtiExceeded(hardDtiExceeded);
        context.setCreditScoreTooLow(creditScoreTooLow);

        evaluateHardKnockouts(context, hardLtvExceeded, hardDtiExceeded, creditScoreTooLow);

        if (!context.getAdverseReasons().isEmpty()) {
            return;
        }

        evaluateManualReviewTriggers(context);
        context.getIncomeSummary().ifPresent(summary -> evaluateIncomeSummary(summary, context));
    }

    private BigDecimal resolveMaxLtvPolicy(CreditTier tier) {
        return switch (tier) {
            case SUPER_PRIME, PRIME -> BigDecimal.valueOf(110.00);
            case NEAR_PRIME -> BigDecimal.valueOf(105.00);
            default -> BigDecimal.valueOf(100.00);
        };
    }

    private void evaluateHardKnockouts(
        UnderwritingContext context,
        boolean hardLtvExceeded,
        boolean hardDtiExceeded,
        boolean creditScoreTooLow
    ) {
        List<String> adverseReasons = context.getAdverseReasons();
        if (hardLtvExceeded) {
            adverseReasons.add("EXCESSIVE_LTV: LTV " + context.getLtv() + "% exceeds absolute maximum ceiling of 135%");
        }
        if (hardDtiExceeded) {
            adverseReasons.add("EXCESSIVE_DTI: Debt-to-Income " + context.getDti() + "% exceeds maximum limit of 50%");
        }
        if (creditScoreTooLow) {
            adverseReasons.add("CREDIT_SCORE_BELOW_MINIMUM: Effective score " + context.getEffectiveScore() + " below 600 threshold");
        }
    }

    private void evaluateManualReviewTriggers(UnderwritingContext context) {
        List<String> manualReviewReasons = context.getManualReviewReasons();
        BigDecimal dti = context.getDti();
        BigDecimal pti = context.getPti();
        int effectiveScore = context.getEffectiveScore();

        if (dti.compareTo(SOFT_DTI_LIMIT) > 0 && dti.compareTo(HARD_DTI_LIMIT) <= 0) {
            manualReviewReasons.add("BORDERLINE_DTI: DTI of " + dti + "% is in review corridor (45.01% - 50.00%)");
        }
        if (pti.compareTo(SOFT_PTI_LIMIT) > 0) {
            manualReviewReasons.add("ELEVATED_PTI: Payment-to-Income of " + pti + "% exceeds 15% guideline");
        }
        if (context.getTotalFinanced().compareTo(HIGH_EXPOSURE_LIMIT) > 0) {
            manualReviewReasons.add("HIGH_EXPOSURE_TICKET: Amount financed exceeds $50,000 authority threshold");
        }
        if (effectiveScore >= 670 && effectiveScore <= 679) {
            manualReviewReasons.add("BORDERLINE_TIER_BOUNDARY: Score " + effectiveScore + " sits immediately beneath Prime tier threshold");
        }
    }

    private void evaluateIncomeSummary(QualifyingIncomeSummary summary, UnderwritingContext context) {
        if (summary.incomeVariancePercent() != null
            && summary.incomeVariancePercent().abs().compareTo(INCOME_VARIANCE_LIMIT) > 0) {
            context.getManualReviewReasons().add("INCOME_VARIANCE_EXCEEDED: Verified income variance of "
                + summary.incomeVariancePercent() + "% exceeds 10% tolerance");
        }
        if (summary.nsfOverdraftCount90d() >= 3) {
            context.getStips().add("BANK_STATEMENT_NSF_EXPLANATION");
        }
        if (summary.undisclosedMonthlyDebtDetected() != null
            && summary.undisclosedMonthlyDebtDetected().compareTo(BigDecimal.ZERO) > 0) {
            context.getStips().add("UNDISCLOSED_DEBT_VERIFICATION");
        }
    }
}
