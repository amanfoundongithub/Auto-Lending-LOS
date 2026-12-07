package com.autolos.decision.service;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class UnderwritingEngine {

    private static final Logger log = LoggerFactory.getLogger(UnderwritingEngine.class);

    private final RestClient collateralClient;
    private final RestClient creditClient;
    private final ComplianceScreeningEngine complianceEngine;

    public UnderwritingEngine(RestClient collateralClient, RestClient creditClient, ComplianceScreeningEngine complianceEngine) {
        this.collateralClient = collateralClient;
        this.creditClient = creditClient;
        this.complianceEngine = complianceEngine;
    }

    public DecisionRenderedPayload evaluate(ApplicationSubmittedPayload app) {
        List<String> adverseReasons = new ArrayList<>();
        List<String> stips = new ArrayList<>();
        List<String> manualReviewReasons = new ArrayList<>();

        // 0. Federal Compliance & Red Flags Pre-Screen
    ComplianceCheckResult compliance = complianceEngine.screen(app.primaryApplicant(), app.coApplicant());
    if (!compliance.passed()) {
        adverseReasons.addAll(compliance.complianceDisqualifications());
        
        // Immediate Compliance Knockout (Do not advance to credit pricing)
        return new DecisionRenderedPayload(
                app.applicationId(),
                ApplicationStatus.DECIDED_DECLINED,
                CreditTier.SUBPRIME,
                580,
                580,
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(),
                adverseReasons,
                null,
                null,
                compliance,
                Instant.now()
        );
    }

    // Ingest any mandatory identity stipulations
    if (compliance.requiredMitigatingStipulations() != null) {
        stips.addAll(compliance.requiredMitigatingStipulations());
    }

        // 1. Collateral Valuation
        VehicleValuationRequest valReq = new VehicleValuationRequest(
                app.vehicle().vin(),
                app.vehicle().make(),
                app.vehicle().model(),
                app.vehicle().year(),
                app.vehicle().mileage(),
                app.vehicle().condition().toString(),
                app.vehicle().purchasePrice()
        );

        VehicleValuationResponse valuation = collateralClient.post()
                .uri("/api/v1/collateral/valuate")
                .body(valReq)
                .retrieve()
                .body(VehicleValuationResponse.class);

        boolean collateralEligible = valuation == null || valuation.eligibleForFinancing();
        if (valuation != null && !valuation.eligibleForFinancing()) {
            adverseReasons.addAll(valuation.knockoutReasons());
        }

        // 2. Primary Credit Pull
        CreditBureauPullRequest primaryCredReq = new CreditBureauPullRequest(
                app.primaryApplicant().taxId(),
                app.primaryApplicant().firstName(),
                app.primaryApplicant().lastName(),
                app.primaryApplicant().dateOfBirth().toString()
        );

        CreditBureauReportResponse primaryCredit = creditClient.post()
                .uri("/api/v1/credit/bureau-pull")
                .body(primaryCredReq)
                .retrieve()
                .body(CreditBureauReportResponse.class);

        int primaryScore = (primaryCredit != null) ? primaryCredit.creditScore() : 580;
        BigDecimal primaryBureauDebt = (primaryCredit != null) ? primaryCredit.totalMonthlyDebtObligations() : BigDecimal.ZERO;
        boolean primaryBankruptcy = primaryCredit != null && primaryCredit.hasBankruptcy();

        if (primaryBankruptcy) {
            adverseReasons.add("BANKRUPTCY_DISQUALIFICATION: Primary applicant has active/recent bankruptcy");
        }

        // 3. Co-Applicant Credit Pull & Score Blending
        ApplicantDto coApp = app.coApplicant();
        Integer coScore = null;
        BigDecimal coBureauDebt = BigDecimal.ZERO;
        boolean hasCoApplicant = (coApp != null && coApp.taxId() != null && !coApp.taxId().isBlank());

        if (hasCoApplicant) {
            CreditBureauPullRequest coCredReq = new CreditBureauPullRequest(
                    coApp.taxId(),
                    coApp.firstName(),
                    coApp.lastName(),
                    coApp.dateOfBirth().toString()
            );

            CreditBureauReportResponse coCredit = creditClient.post()
                    .uri("/api/v1/credit/bureau-pull")
                    .body(coCredReq)
                    .retrieve()
                    .body(CreditBureauReportResponse.class);

            if (coCredit != null) {
                coScore = coCredit.creditScore();
                coBureauDebt = coCredit.totalMonthlyDebtObligations() != null ? coCredit.totalMonthlyDebtObligations() : BigDecimal.ZERO;
                if (coCredit.hasBankruptcy()) {
                    adverseReasons.add("BANKRUPTCY_DISQUALIFICATION: Co-applicant has active/recent bankruptcy");
                }
            }
        }

        int effectiveScore = hasCoApplicant && coScore != null
                ? (int) Math.round((primaryScore + coScore) / 2.0)
                : primaryScore;

        CreditTier tier = determineCreditTier(effectiveScore);

        // 4. Trade-In & Negative Equity
        BigDecimal tradeAllowance = app.dealStructure().tradeInAllowance() != null ? app.dealStructure().tradeInAllowance() : BigDecimal.ZERO;
        BigDecimal tradePayoff = app.dealStructure().tradeInPayoff() != null ? app.dealStructure().tradeInPayoff() : BigDecimal.ZERO;

        BigDecimal netTradeEquity = tradeAllowance.subtract(tradePayoff);
        BigDecimal negativeEquity = netTradeEquity.compareTo(BigDecimal.ZERO) < 0 ? netTradeEquity.abs() : BigDecimal.ZERO;

        BigDecimal maxAllowableNegativeEquity = switch (tier) {
            case SUPER_PRIME, PRIME -> BigDecimal.valueOf(6000.00);
            case NEAR_PRIME -> BigDecimal.valueOf(3500.00);
            default -> BigDecimal.valueOf(1500.00);
        };

        if (negativeEquity.compareTo(maxAllowableNegativeEquity) > 0) {
            adverseReasons.add("EXCESSIVE_NEGATIVE_EQUITY: Negative equity $" + negativeEquity
                    + " exceeds tier ceiling of $" + maxAllowableNegativeEquity);
        }

        if (negativeEquity.compareTo(BigDecimal.ZERO) > 0) {
            stips.add("PRIOR_LIENHOLDER_PAYOFF_LETTER");
            if (app.dealStructure().gapInsuranceAmount() == null || app.dealStructure().gapInsuranceAmount().compareTo(BigDecimal.ZERO) == 0) {
                stips.add("MANDATORY_GAP_INSURANCE_ELECTION");
            }
        }

        // 5. Total Financed & Financial Ratios
        BigDecimal totalFinanced = app.dealStructure().requestedLoanAmount()
                .add(negativeEquity)
                .add(app.dealStructure().gapInsuranceAmount() != null ? app.dealStructure().gapInsuranceAmount() : BigDecimal.ZERO)
                .add(app.dealStructure().warrantyAmount() != null ? app.dealStructure().warrantyAmount() : BigDecimal.ZERO);

        BigDecimal collateralBase = (valuation != null && valuation.wholesaleValue().compareTo(BigDecimal.ZERO) > 0)
                ? valuation.wholesaleValue()
                : app.vehicle().purchasePrice();

        BigDecimal ltv = totalFinanced
                .divide(collateralBase, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        int tenor = app.dealStructure().tenorMonths();

        // 6. Pricing & Dealer Reserve Split
        BigDecimal buyRate = determineBuyRate(tier);
        BigDecimal requestedMarkup = app.dealStructure().dealerMarkupRate() != null ? app.dealStructure().dealerMarkupRate() : BigDecimal.ZERO;
        DealerReserveDetails dealerReserve = calculateDealerReserve(tier, tenor, totalFinanced, requestedMarkup, BigDecimal.ZERO);
        BigDecimal contractApr = dealerReserve.contractApr();
        BigDecimal contractMonthlyPayment = dealerReserve.contractMonthlyPayment();

        // 7. Capacity Ratios
        BigDecimal grossHouseholdIncome = app.primaryApplicant().monthlyGrossIncome()
                .add(hasCoApplicant && coApp.monthlyGrossIncome() != null ? coApp.monthlyGrossIncome() : BigDecimal.ZERO);

        BigDecimal householdHousingExpense = app.primaryApplicant().monthlyHousingExpense()
                .add(hasCoApplicant && coApp.monthlyHousingExpense() != null ? coApp.monthlyHousingExpense() : BigDecimal.ZERO);

        BigDecimal totalMonthlyDebt = householdHousingExpense.add(primaryBureauDebt).add(coBureauDebt).add(contractMonthlyPayment);

        BigDecimal dti = totalMonthlyDebt
                .divide(grossHouseholdIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pti = contractMonthlyPayment
                .divide(grossHouseholdIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        // 8. Policy Ceilings & Review Triggers
        BigDecimal maxLtvPolicy = switch (tier) {
            case SUPER_PRIME, PRIME -> BigDecimal.valueOf(110.00);
            case NEAR_PRIME -> BigDecimal.valueOf(105.00);
            default -> BigDecimal.valueOf(100.00);
        };

        boolean hardLtvExceeded = ltv.compareTo(BigDecimal.valueOf(135.00)) > 0;
        boolean hardDtiExceeded = dti.compareTo(BigDecimal.valueOf(50.00)) > 0;
        boolean creditScoreTooLow = effectiveScore < 600;

        // Hard Knockouts -> Decline
        if (hardLtvExceeded) {
            adverseReasons.add("EXCESSIVE_LTV: LTV " + ltv + "% exceeds absolute maximum ceiling of 135%");
        }
        if (hardDtiExceeded) {
            adverseReasons.add("EXCESSIVE_DTI: Debt-to-Income " + dti + "% exceeds maximum limit of 50%");
        }
        if (creditScoreTooLow) {
            adverseReasons.add("CREDIT_SCORE_BELOW_MINIMUM: Effective score " + effectiveScore + " below 600 threshold");
        }

        // Soft Grey-Area Triggers -> Route to Underwriter Manual Review
        if (adverseReasons.isEmpty()) {
            if (dti.compareTo(BigDecimal.valueOf(45.00)) > 0 && dti.compareTo(BigDecimal.valueOf(50.00)) <= 0) {
                manualReviewReasons.add("BORDERLINE_DTI: DTI of " + dti + "% is in review corridor (45.01% - 50.00%)");
            }
            if (pti.compareTo(BigDecimal.valueOf(15.00)) > 0) {
                manualReviewReasons.add("ELEVATED_PTI: Payment-to-Income of " + pti + "% exceeds 15% guideline");
            }
            if (totalFinanced.compareTo(BigDecimal.valueOf(50000.00)) > 0) {
                manualReviewReasons.add("HIGH_EXPOSURE_TICKET: Amount financed exceeds $50,000 authority threshold");
            }
            if (effectiveScore >= 670 && effectiveScore <= 679) {
                manualReviewReasons.add("BORDERLINE_TIER_BOUNDARY: Score " + effectiveScore + " sits immediately beneath Prime tier threshold");
            }
        }

        // 9. Render Decision State
        boolean eligibleForCounterOffer = adverseReasons.isEmpty()
                && manualReviewReasons.isEmpty()
                && ltv.compareTo(maxLtvPolicy) > 0
                && !hardLtvExceeded
                && collateralEligible
                && effectiveScore >= 620
                && !hardDtiExceeded;

        ApplicationStatus status;
        BigDecimal approvedAmount;
        CounterOfferDetails counterOffer = null;

        if (!adverseReasons.isEmpty()) {
            status = ApplicationStatus.DECIDED_DECLINED;
            approvedAmount = BigDecimal.ZERO;
            buyRate = BigDecimal.ZERO;
            contractApr = BigDecimal.ZERO;
        } else if (!manualReviewReasons.isEmpty()) {
            // Soft triggers route to Underwriter Workbench
            status = ApplicationStatus.PENDING_MANUAL_REVIEW;
            approvedAmount = totalFinanced;
            adverseReasons.addAll(manualReviewReasons); // Preserved in snapshot as review triggers
            log.info("[MANUAL REVIEW ROUTED] AppId='{}', Triggers={}", app.applicationId(), manualReviewReasons);
        } else if (eligibleForCounterOffer) {
            status = ApplicationStatus.DECIDED_COUNTER_OFFER;
            BigDecimal maxAllowedAdvance = collateralBase.multiply(maxLtvPolicy).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal requiredExcess = totalFinanced.subtract(maxAllowedAdvance);
            BigDecimal currentDown = app.dealStructure().downPayment() != null ? app.dealStructure().downPayment() : BigDecimal.ZERO;
            BigDecimal requiredTotalDown = currentDown.add(requiredExcess);

            counterOffer = new CounterOfferDetails(
                    "CTR-OFR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    app.dealStructure().requestedLoanAmount(),
                    maxAllowedAdvance,
                    currentDown,
                    requiredTotalDown,
                    requiredExcess,
                    maxLtvPolicy,
                    ltv,
                    tenor,
                    "LTV of " + ltv + "% exceeds policy ceiling of " + maxLtvPolicy + "%. Increase down payment by $" + requiredExcess + " to offset debt.",
                    Instant.now().plus(7, ChronoUnit.DAYS)
            );
            approvedAmount = maxAllowedAdvance;
            stips.add("PROOF_OF_FULL_COVERAGE_INSURANCE");
            stips.add("PROOF_OF_DOWN_PAYMENT_FUNDS");
        } else {
            status = ApplicationStatus.DECIDED_APPROVED;
            approvedAmount = totalFinanced;
            if (!stips.contains("PROOF_OF_FULL_COVERAGE_INSURANCE")) {
                stips.add("PROOF_OF_FULL_COVERAGE_INSURANCE");
            }
            if (tier == CreditTier.NEAR_PRIME || tier == CreditTier.SUBPRIME) {
                stips.add("PROOF_OF_INCOME_RECENT_PAYSTUB");
            }
        }

        return new DecisionRenderedPayload(
                app.applicationId(),
                status,
                tier,
                effectiveScore,
                primaryScore,
                coScore,
                approvedAmount,
                buyRate,
                contractApr,
                ltv,
                dti,
                pti,
                stips,
                adverseReasons,
                counterOffer,
                dealerReserve,
                compliance,
                Instant.now()
        );
    }

    public DecisionRenderedPayload applyManualDecision(
            DecisionRenderedPayload currentSnapshot,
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
                    Instant.now()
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
                freshReserve.buyRate(),
                freshReserve.contractApr(),
                currentSnapshot.ltvRatio(),
                currentSnapshot.dtiRatio(),
                currentSnapshot.ptiRatio(),
                combinedStips,
                List.of(), // cleared adverse reasons upon override
                null,
                freshReserve,
                Instant.now()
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
            CreditTier tier,
            int tenor,
            BigDecimal principal,
            BigDecimal requestedMarkup,
            BigDecimal discretionaryDiscount) {

        BigDecimal standardBuyRate = determineBuyRate(tier);
        BigDecimal effectiveBuyRate = standardBuyRate.subtract(discretionaryDiscount != null ? discretionaryDiscount : BigDecimal.ZERO)
                .max(BigDecimal.valueOf(2.00)); // Statutory/policy floor

        BigDecimal maxAllowedMarkup = switch (tenor) {
            case 12, 24, 36, 48, 60 -> BigDecimal.valueOf(2.00);
            case 72 -> BigDecimal.valueOf(1.50);
            default -> BigDecimal.valueOf(1.00);
        };

        BigDecimal markupToApply = requestedMarkup != null ? requestedMarkup : BigDecimal.ZERO;
        BigDecimal effectiveMarkup = markupToApply.min(maxAllowedMarkup);
        BigDecimal contractApr = effectiveBuyRate.add(effectiveMarkup);

        BigDecimal contractMonthlyRate = contractApr.divide(BigDecimal.valueOf(1200), 8, RoundingMode.HALF_UP);
        BigDecimal buyMonthlyRate = effectiveBuyRate.divide(BigDecimal.valueOf(1200), 8, RoundingMode.HALF_UP);

        BigDecimal contractPayment = calculateMonthlyPayment(principal, contractMonthlyRate, tenor);
        BigDecimal buyPayment = calculateMonthlyPayment(principal, buyMonthlyRate, tenor);

        BigDecimal monthlySpread = contractPayment.subtract(buyPayment);
        BigDecimal totalInterestSpread = monthlySpread.multiply(BigDecimal.valueOf(tenor)).setScale(2, RoundingMode.HALF_UP);

        BigDecimal dealerReserveAmount = totalInterestSpread.multiply(BigDecimal.valueOf(0.75)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal lenderRetainedAmount = totalInterestSpread.subtract(dealerReserveAmount).setScale(2, RoundingMode.HALF_UP);

        return new DealerReserveDetails(
                markupToApply,
                effectiveMarkup,
                effectiveBuyRate,
                contractApr,
                contractPayment,
                buyPayment,
                monthlySpread,
                totalInterestSpread,
                BigDecimal.valueOf(75.00),
                dealerReserveAmount,
                lenderRetainedAmount,
                90
        );
    }

    public BigDecimal calculateMonthlyPayment(BigDecimal principal, BigDecimal monthlyRate, int months) {
        if (principal == null || principal.compareTo(BigDecimal.ZERO) == 0 || months <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        double r = monthlyRate.doubleValue();
        double denom = 1.0 - Math.pow(1.0 + r, -months);
        return principal.multiply(BigDecimal.valueOf(r / denom)).setScale(2, RoundingMode.HALF_UP);
    }

    private CreditTier determineCreditTier(int score) {
        if (score >= 740) return CreditTier.SUPER_PRIME;
        if (score >= 680) return CreditTier.PRIME;
        if (score >= 620) return CreditTier.NEAR_PRIME;
        return CreditTier.SUBPRIME;
    }
}