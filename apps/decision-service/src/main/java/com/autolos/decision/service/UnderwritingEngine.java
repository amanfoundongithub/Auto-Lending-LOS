package com.autolos.decision.service;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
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

        if (valuation != null && !valuation.eligibleForFinancing()) {
            adverseReasons.addAll(valuation.knockoutReasons());
        }

        // 2. Fetch Credit Bureau Report
        CreditBureauPullRequest credReq = new CreditBureauPullRequest(
                app.primaryApplicant().taxId(),
                app.primaryApplicant().firstName(),
                app.primaryApplicant().lastName(),
                app.primaryApplicant().dateOfBirth().toString()
        );

        CreditBureauReportResponse creditReport = creditClient.post()
                .uri("/api/v1/credit/bureau-pull")
                .body(credReq)
                .retrieve()
                .body(CreditBureauReportResponse.class);

        int creditScore = (creditReport != null) ? creditReport.creditScore() : 580;
        CreditTier tier = (creditReport != null) 
                ? CreditTier.valueOf(creditReport.creditTier()) 
                : CreditTier.SUBPRIME;

        if (creditReport != null && creditReport.hasBankruptcy()) {
            adverseReasons.add("BANKRUPTCY_DISQUALIFICATION: Applicant has active/recent bankruptcy");
        }

        // 3. Compute Real Ratios
        BigDecimal totalFinanced = app.dealStructure().requestedLoanAmount()
                .add(app.dealStructure().gapInsuranceAmount())
                .add(app.dealStructure().warrantyAmount());

        // Use Appraised Wholesale Value for LTV if available
        BigDecimal collateralBase = (valuation != null && valuation.wholesaleValue().compareTo(BigDecimal.ZERO) > 0)
                ? valuation.wholesaleValue()
                : app.vehicle().purchasePrice();

        BigDecimal ltv = totalFinanced
                .divide(collateralBase, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        // Compute Monthly Auto Payment (approximate amortization)
        BigDecimal monthlyRate = BigDecimal.valueOf(0.0799 / 12);
        int tenor = app.dealStructure().tenorMonths();
        BigDecimal estimatedPayment = totalFinanced.multiply(monthlyRate)
                .divide(BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.pow(1 + monthlyRate.doubleValue(), -tenor))), 2, RoundingMode.HALF_UP);

        BigDecimal grossMonthlyIncome = app.primaryApplicant().monthlyGrossIncome();
        BigDecimal housingExpense = app.primaryApplicant().monthlyHousingExpense();
        BigDecimal bureauDebt = (creditReport != null) ? creditReport.totalMonthlyDebtObligations() : BigDecimal.ZERO;

        BigDecimal totalMonthlyDebt = housingExpense.add(bureauDebt).add(estimatedPayment);

        BigDecimal dti = totalMonthlyDebt
                .divide(grossMonthlyIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pti = estimatedPayment
                .divide(grossMonthlyIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        // 4. Knockout Checks
        if (ltv.compareTo(BigDecimal.valueOf(125.0)) > 0) {
            adverseReasons.add("EXCESSIVE_LTV: LTV " + ltv + "% exceeds maximum limit of 125%");
        }
        if (dti.compareTo(BigDecimal.valueOf(50.0)) > 0) {
            adverseReasons.add("EXCESSIVE_DTI: Debt-to-Income " + dti + "% exceeds maximum limit of 50%");
        }
        if (creditScore < 600) {
            adverseReasons.add("CREDIT_SCORE_BELOW_MINIMUM: Score " + creditScore + " below 600 threshold");
        }

        // 5. Build Decision
        ApplicationStatus status;
        BigDecimal buyRate;
        BigDecimal contractApr;

        if (!adverseReasons.isEmpty()) {
            status = ApplicationStatus.DECIDED_DECLINED;
            buyRate = BigDecimal.ZERO;
            contractApr = BigDecimal.ZERO;
        } else {
            status = ApplicationStatus.DECIDED_APPROVED;
            buyRate = switch (tier) {
                case SUPER_PRIME -> BigDecimal.valueOf(5.49);
                case PRIME -> BigDecimal.valueOf(6.99);
                case NEAR_PRIME -> BigDecimal.valueOf(9.49);
                default -> BigDecimal.valueOf(13.99);
            };
            contractApr = buyRate.add(app.dealStructure().dealerMarkupRate());
            stips.add("PROOF_OF_FULL_COVERAGE_INSURANCE");
            if (tier == CreditTier.NEAR_PRIME || tier == CreditTier.SUBPRIME) {
                stips.add("PROOF_OF_INCOME_RECENT_PAYSTUB");
            }
        }

        return new DecisionRenderedPayload(
                app.applicationId(),
                app.dealerId(),
                app.customerId(),
                status,
                tier,
                creditScore,
                status == ApplicationStatus.DECIDED_APPROVED ? totalFinanced : BigDecimal.ZERO,
                buyRate,
                contractApr,
                ltv,
                dti,
                pti,
                stips,
                adverseReasons
        );
    }
}