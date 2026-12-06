package com.autolos.decision.service;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.CounterOfferDetails;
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

    public UnderwritingEngine(RestClient collateralClient, RestClient creditClient) {
        this.collateralClient = collateralClient;
        this.creditClient = creditClient;
    }

    public DecisionRenderedPayload evaluate(ApplicationSubmittedPayload app) {
        List<String> adverseReasons = new ArrayList<>();
        List<String> stips = new ArrayList<>();

        // 1. Fetch Collateral Valuation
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

        // 2. Fetch Primary Credit Report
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

        // 3. Fetch Optional Co-Applicant Credit Report & Blend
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

        // Blended Score Strategy: If co-applicant is present, rate is priced off the average score
        int effectiveScore = hasCoApplicant && coScore != null
                ? (int) Math.round((primaryScore + coScore) / 2.0)
                : primaryScore;

        CreditTier tier = determineCreditTier(effectiveScore);

        // 4. Trade-In & Negative Equity Calculations
        BigDecimal tradeAllowance = app.dealStructure().tradeInAllowance() != null
                ? app.dealStructure().tradeInAllowance()
                : BigDecimal.ZERO;
        BigDecimal tradePayoff = app.dealStructure().tradeInPayoff() != null
                ? app.dealStructure().tradeInPayoff()
                : BigDecimal.ZERO;

        BigDecimal netTradeEquity = tradeAllowance.subtract(tradePayoff);
        BigDecimal negativeEquity = netTradeEquity.compareTo(BigDecimal.ZERO) < 0
                ? netTradeEquity.abs()
                : BigDecimal.ZERO;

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

        // 5. Household Income, Debt, and Ratio Aggregations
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

        BigDecimal monthlyRate = BigDecimal.valueOf(0.0799 / 12);
        int tenor = app.dealStructure().tenorMonths();
        BigDecimal estimatedPayment = totalFinanced.multiply(monthlyRate)
                .divide(BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.pow(1 + monthlyRate.doubleValue(), -tenor))), 2, RoundingMode.HALF_UP);

        BigDecimal grossHouseholdIncome = app.primaryApplicant().monthlyGrossIncome()
                .add(hasCoApplicant && coApp.monthlyGrossIncome() != null ? coApp.monthlyGrossIncome() : BigDecimal.ZERO);

        BigDecimal householdHousingExpense = app.primaryApplicant().monthlyHousingExpense()
                .add(hasCoApplicant && coApp.monthlyHousingExpense() != null ? coApp.monthlyHousingExpense() : BigDecimal.ZERO);

        BigDecimal totalMonthlyDebt = householdHousingExpense.add(primaryBureauDebt).add(coBureauDebt).add(estimatedPayment);

        BigDecimal dti = totalMonthlyDebt
                .divide(grossHouseholdIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pti = estimatedPayment
                .divide(grossHouseholdIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        // 6. Policy Caps & Knockouts
        BigDecimal maxLtvPolicy = switch (tier) {
            case SUPER_PRIME, PRIME -> BigDecimal.valueOf(110.00);
            case NEAR_PRIME -> BigDecimal.valueOf(105.00);
            default -> BigDecimal.valueOf(100.00);
        };

        boolean ltvExceeded = ltv.compareTo(maxLtvPolicy) > 0;
        boolean hardLtvExceeded = ltv.compareTo(BigDecimal.valueOf(135.00)) > 0;
        boolean dtiExceeded = dti.compareTo(BigDecimal.valueOf(50.00)) > 0;
        boolean creditScoreTooLow = effectiveScore < 600;

        if (hardLtvExceeded) {
            adverseReasons.add("EXCESSIVE_LTV: LTV " + ltv + "% exceeds absolute maximum ceiling of 135%");
        }
        if (dtiExceeded) {
            adverseReasons.add("EXCESSIVE_DTI: Debt-to-Income " + dti + "% exceeds maximum limit of 50%");
        }
        if (creditScoreTooLow) {
            adverseReasons.add("CREDIT_SCORE_BELOW_MINIMUM: Effective score " + effectiveScore + " below 600 threshold");
        }

        BigDecimal buyRate = switch (tier) {
            case SUPER_PRIME -> BigDecimal.valueOf(5.49);
            case PRIME -> BigDecimal.valueOf(6.99);
            case NEAR_PRIME -> BigDecimal.valueOf(9.49);
            default -> BigDecimal.valueOf(13.99);
        };
        BigDecimal contractApr = buyRate.add(app.dealStructure().dealerMarkupRate() != null
                ? app.dealStructure().dealerMarkupRate()
                : BigDecimal.ZERO);

        // 7. Render Decision
        boolean eligibleForCounterOffer = adverseReasons.isEmpty()
                && ltvExceeded
                && !hardLtvExceeded
                && collateralEligible
                && effectiveScore >= 620
                && !dtiExceeded;

        ApplicationStatus status;
        BigDecimal approvedAmount;
        CounterOfferDetails counterOffer = null;

        if (eligibleForCounterOffer) {
            status = ApplicationStatus.DECIDED_COUNTER_OFFER;

            BigDecimal maxAllowedAdvance = collateralBase
                    .multiply(maxLtvPolicy)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            BigDecimal requiredExcess = totalFinanced.subtract(maxAllowedAdvance);
            BigDecimal currentDown = app.dealStructure().downPayment() != null
                    ? app.dealStructure().downPayment()
                    : BigDecimal.ZERO;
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
            if (!stips.contains("PROOF_OF_FULL_COVERAGE_INSURANCE")) {
                stips.add("PROOF_OF_FULL_COVERAGE_INSURANCE");
            }
            stips.add("PROOF_OF_DOWN_PAYMENT_FUNDS");

        } else if (!adverseReasons.isEmpty()) {
            status = ApplicationStatus.DECIDED_DECLINED;
            approvedAmount = BigDecimal.ZERO;
            buyRate = BigDecimal.ZERO;
            contractApr = BigDecimal.ZERO;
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
                Instant.now()
        );
    }

    private CreditTier determineCreditTier(int score) {
        if (score >= 740) return CreditTier.SUPER_PRIME;
        if (score >= 680) return CreditTier.PRIME;
        if (score >= 620) return CreditTier.NEAR_PRIME;
        return CreditTier.SUBPRIME;
    }
}