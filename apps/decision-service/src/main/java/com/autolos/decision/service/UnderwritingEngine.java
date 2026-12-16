package com.autolos.decision.service;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.CoApplicantCreditScore;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import com.autolos.contracts.events.SubmissionDealScenario;
import com.autolos.decision.client.IncomeServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class UnderwritingEngine {

    private final RestClient collateralClient;
    private final RestClient creditClient;
    private final ComplianceScreeningEngine complianceEngine;
    private final RestClient dealerClient;
    private final RestClient customerClient;
    private final IncomeServiceClient incomeServiceClient;

    public UnderwritingEngine(
        @Qualifier("collateralClient") RestClient collateralClient,
        @Qualifier("creditClient") RestClient creditClient,
        @Qualifier("dealerClient") RestClient dealerClient,
        @Qualifier("customerClient") RestClient customerClient,
        ComplianceScreeningEngine complianceEngine,
        IncomeServiceClient incomeServiceClient) {
        this.collateralClient = collateralClient;
        this.creditClient = creditClient;
        this.dealerClient = dealerClient;
        this.customerClient = customerClient;
        this.complianceEngine = complianceEngine;
        this.incomeServiceClient = incomeServiceClient;
    }

    public DecisionRenderedPayload evaluate(ApplicationSubmittedPayload app) {
        List<String> adverseReasons = new ArrayList<>();
        List<String> stips = new ArrayList<>();
        List<String> manualReviewReasons = new ArrayList<>();
        List<ApplicantDto> coApplicants = app.coApplicants() == null ? new ArrayList<>() : new ArrayList<>(app.coApplicants());
        if (coApplicants.isEmpty() && app.coApplicant() != null) coApplicants.add(app.coApplicant());
        DealStructureDto dealStructure = selectedDealStructure(app);
        CustomerExposureResponse customerExposure = getCustomerExposure(app);

        // 0. Federal Compliance & Red Flags Pre-Screen
        ComplianceCheckResult compliance = complianceEngine.screen(
            app.primaryApplicant(), coApplicants, app.primaryApplicantDetails(), app.coApplicantDetails());
        if (hasSanctionsFlag(customerExposure)) {
            compliance = includeHouseholdSanctions(compliance, customerExposure);
        }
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
                Instant.now(),
                app.selectedDealScenarioId(),
                List.of(),
                householdExposure(customerExposure),
                kycStatus(customerExposure)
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
        BigDecimal coBureauDebt = BigDecimal.ZERO;
        List<CoApplicantCreditScore> coApplicantCreditScores = new ArrayList<>();
        List<Integer> availableCoScores = new ArrayList<>();
        for (ApplicantDto coApp : coApplicants) {
            if (coApp == null || coApp.taxId() == null || coApp.taxId().isBlank()) continue;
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

            Integer score = coCredit == null ? null : coCredit.creditScore();
            BigDecimal debt = coCredit == null || coCredit.totalMonthlyDebtObligations() == null
                ? BigDecimal.ZERO : coCredit.totalMonthlyDebtObligations();
            boolean bankruptcy = coCredit != null && coCredit.hasBankruptcy();
            coBureauDebt = coBureauDebt.add(debt);
            if (score != null) availableCoScores.add(score);
            coApplicantCreditScores.add(new CoApplicantCreditScore(
                coApp.customerId(), coApp.firstName(), coApp.lastName(), score, debt, bankruptcy));
            if (bankruptcy) {
                adverseReasons.add("BANKRUPTCY_DISQUALIFICATION: Co-applicant " + coApp.firstName()
                    + " " + coApp.lastName() + " has active/recent bankruptcy");
            }
        }

        int effectiveScore = availableCoScores.isEmpty()
            ? primaryScore
            : (int) Math.round((primaryScore + availableCoScores.stream().mapToInt(Integer::intValue).sum())
            / (double) (availableCoScores.size() + 1));
        Integer coScore = availableCoScores.isEmpty() ? null : availableCoScores.get(0);

        CreditTier tier = determineCreditTier(effectiveScore);

        // 4. Trade-In & Negative Equity
        BigDecimal tradeAllowance = dealStructure.tradeInAllowance() != null ? dealStructure.tradeInAllowance() : BigDecimal.ZERO;
        BigDecimal tradePayoff = dealStructure.tradeInPayoff() != null ? dealStructure.tradeInPayoff() : BigDecimal.ZERO;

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
            if (dealStructure.gapInsuranceAmount() == null || dealStructure.gapInsuranceAmount().compareTo(BigDecimal.ZERO) == 0) {
                stips.add("MANDATORY_GAP_INSURANCE_ELECTION");
            }
        }

        // 5. Total Financed & Financial Ratios
        BigDecimal totalFinanced = dealStructure.requestedLoanAmount()
            .add(negativeEquity)
            .add(dealStructure.gapInsuranceAmount() != null ? dealStructure.gapInsuranceAmount() : BigDecimal.ZERO)
            .add(dealStructure.warrantyAmount() != null ? dealStructure.warrantyAmount() : BigDecimal.ZERO);

        BigDecimal documentedBookValue = app.vehicleDetails() == null ? null : app.vehicleDetails().verifiedBookValue();
        BigDecimal documentedMsrp = app.vehicleDetails() == null ? null : app.vehicleDetails().msrp();
        BigDecimal collateralBase = (valuation != null && valuation.wholesaleValue().compareTo(BigDecimal.ZERO) > 0)
            ? valuation.wholesaleValue()
            : documentedBookValue != null && documentedBookValue.compareTo(BigDecimal.ZERO) > 0
            ? documentedBookValue
            : documentedMsrp != null && documentedMsrp.compareTo(BigDecimal.ZERO) > 0
            ? documentedMsrp : app.vehicle().purchasePrice();

        BigDecimal ltv = totalFinanced
            .divide(collateralBase, 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(100))
            .setScale(2, RoundingMode.HALF_UP);

        int tenor = dealStructure.tenorMonths();

        // 6. Pricing & Dynamic Dealer Tier Reserve Split
        BigDecimal requestedMarkup = dealStructure.dealerMarkupRate() != null ? dealStructure.dealerMarkupRate() : BigDecimal.ZERO;
        DealerReserveDetails dealerReserve = calculateDealerReserve(
            app.applicationId(),
            app.dealerId(),
            tier,
            tenor,
            totalFinanced,
            requestedMarkup,
            BigDecimal.ZERO
        );
        BigDecimal buyRate = dealerReserve.finalBuyRate();
        BigDecimal contractApr = dealerReserve.contractApr();
        BigDecimal contractMonthlyPayment = dealerReserve.contractMonthlyPayment();

        // 7. Capacity Ratios (with authoritative income-service integration)
        BigDecimal statedHouseholdIncome = monthlyGrossIncome(app.primaryApplicant(), app.primaryApplicantDetails());
        BigDecimal householdHousingExpense = monthlyHousingExpense(app.primaryApplicant(), app.primaryApplicantDetails());
        List<SubmissionApplicantDetails> coApplicantDetails = app.coApplicantDetails() == null
            ? List.of() : app.coApplicantDetails();
        for (int i = 0; i < coApplicants.size(); i++) {
            ApplicantDto coApplicant = coApplicants.get(i);
            if (coApplicant == null) continue;
            SubmissionApplicantDetails details = i < coApplicantDetails.size() ? coApplicantDetails.get(i) : null;
            statedHouseholdIncome = statedHouseholdIncome.add(monthlyGrossIncome(coApplicant, details));
            householdHousingExpense = householdHousingExpense.add(monthlyHousingExpense(coApplicant, details));
        }

        Optional<QualifyingIncomeSummary> incomeSummaryOpt = incomeServiceClient.fetchQualifyingSummary(app.applicationId());

        BigDecimal grossHouseholdIncome = incomeSummaryOpt
            .map(QualifyingIncomeSummary::totalQualifyingMonthlyIncome)
            .filter(val -> val != null && val.compareTo(BigDecimal.ZERO) > 0)
            .orElse(statedHouseholdIncome);

        BigDecimal undisclosedMonthlyDebt = incomeSummaryOpt
            .map(QualifyingIncomeSummary::undisclosedMonthlyDebtDetected)
            .orElse(BigDecimal.ZERO);

        BigDecimal totalMonthlyDebt = householdHousingExpense
            .add(primaryBureauDebt)
            .add(coBureauDebt)
            .add(undisclosedMonthlyDebt)
            .add(contractMonthlyPayment);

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
            incomeSummaryOpt.ifPresent(summary -> {
                if (summary.incomeVariancePercent() != null
                    && summary.incomeVariancePercent().abs().compareTo(BigDecimal.valueOf(10.00)) > 0) {
                    manualReviewReasons.add("INCOME_VARIANCE_EXCEEDED: Verified income variance of "
                        + summary.incomeVariancePercent() + "% exceeds 10% tolerance");
                }
                if (summary.nsfOverdraftCount90d() >= 3) {
                    stips.add("BANK_STATEMENT_NSF_EXPLANATION");
                }
                if (summary.undisclosedMonthlyDebtDetected() != null
                    && summary.undisclosedMonthlyDebtDetected().compareTo(BigDecimal.ZERO) > 0) {
                    stips.add("UNDISCLOSED_DEBT_VERIFICATION");
                }
            });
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
            BigDecimal currentDown = dealStructure.downPayment() != null ? dealStructure.downPayment() : BigDecimal.ZERO;
            BigDecimal requiredTotalDown = currentDown.add(requiredExcess);

            counterOffer = new CounterOfferDetails(
                "CTR-OFR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                dealStructure.requestedLoanAmount(),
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
            boolean alreadyIncomeVerified = incomeSummaryOpt
                .map(s -> s.assessmentStatus() != null
                    && ("AUTO_VERIFIED".equals(s.assessmentStatus().name())
                    || "UW_VERIFIED".equals(s.assessmentStatus().name())))
                .orElse(false);
            if (!alreadyIncomeVerified && (tier == CreditTier.NEAR_PRIME || tier == CreditTier.SUBPRIME)) {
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
            Instant.now(),
            app.selectedDealScenarioId(),
            coApplicantCreditScores,
            householdExposure(customerExposure),
            kycStatus(customerExposure)
        );
    }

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

    private CustomerExposureResponse getCustomerExposure(ApplicationSubmittedPayload app) {
        String customerId = app.customerId();
        if (customerId == null || customerId.isBlank()) {
            customerId = app.primaryApplicant() == null ? null : app.primaryApplicant().customerId();
        }
        if (customerId == null || customerId.isBlank()) return null;
        return customerClient.get()
            .uri("/api/v1/customers/{customerId}/exposure", customerId)
            .retrieve()
            .body(CustomerExposureResponse.class);
    }

    private boolean hasSanctionsFlag(CustomerExposureResponse exposure) {
        return exposure != null && ("FLAGGED_SANCTIONS".equalsIgnoreCase(exposure.customerStatus())
            || "CONFIRMED_HIT".equalsIgnoreCase(exposure.ofacSanctionsStatus())
            || exposure.anyLinkedMemberSanctioned());
    }

    private ComplianceCheckResult includeHouseholdSanctions(
        ComplianceCheckResult compliance,
        CustomerExposureResponse exposure) {
        List<String> disqualifications = new ArrayList<>(compliance.complianceDisqualifications());
        String detail;
        if (exposure.anyLinkedMemberSanctioned()) {
            detail = "A linked household member is flagged for sanctions";
            disqualifications.add("OFAC_SANCTION_VIOLATION: A linked household member is flagged for sanctions");
        } else {
            detail = "The customer profile is flagged for sanctions";
            disqualifications.add("OFAC_SANCTION_VIOLATION: The customer profile is flagged for sanctions");
        }
        return new ComplianceCheckResult(
            false,
            true,
            compliance.ofacHitDetails() == null ? detail : compliance.ofacHitDetails() + "; " + detail,
            compliance.ssnDeceasedRecord(),
            compliance.ssnIssuedPriorToDob(),
            compliance.addressMismatch(),
            compliance.highRiskAddress(),
            compliance.requiredMitigatingStipulations(),
            disqualifications,
            compliance.screenedAt());
    }

    private BigDecimal householdExposure(CustomerExposureResponse exposure) {
        return exposure == null || exposure.totalHouseholdExposure() == null
            ? BigDecimal.ZERO : exposure.totalHouseholdExposure();
    }

    private String kycStatus(CustomerExposureResponse exposure) {
        return exposure == null || exposure.kycOverallStatus() == null
            ? "PENDING" : exposure.kycOverallStatus();
    }

    private DealStructureDto selectedDealStructure(ApplicationSubmittedPayload application) {
        List<SubmissionDealScenario> scenarios = application.dealScenarios();
        if (scenarios != null && !scenarios.isEmpty()) {
            SubmissionDealScenario selected = scenarios.stream()
                .filter(scenario -> application.selectedDealScenarioId() != null
                    ? application.selectedDealScenarioId().equals(scenario.scenarioId())
                    : scenario.selected())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                    "No selected deal scenario in submission " + application.applicationId()));
            if (selected.underwritingInputs() == null) {
                throw new IllegalArgumentException("Selected deal scenario has no underwriting inputs: " + selected.scenarioId());
            }
            return selected.underwritingInputs();
        }
        if (application.dealStructure() == null) {
            throw new IllegalArgumentException("Submission has no deal structure: " + application.applicationId());
        }
        return application.dealStructure();
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal monthlyGrossIncome(ApplicantDto applicant, SubmissionApplicantDetails details) {
        if (details != null && details.employment() != null) {
            BigDecimal verified = details.employment().verifiedGrossMonthlyIncome();
            if (verified != null) return verified;
            return zeroIfNull(details.employment().statedGrossMonthlyIncome())
                .add(zeroIfNull(details.employment().otherMonthlyIncome()));
        }
        return applicant == null ? BigDecimal.ZERO : zeroIfNull(applicant.monthlyGrossIncome());
    }

    private BigDecimal monthlyHousingExpense(ApplicantDto applicant, SubmissionApplicantDetails details) {
        if (details != null && details.monthlyHousingPayment() != null) return details.monthlyHousingPayment();
        return applicant == null ? BigDecimal.ZERO : zeroIfNull(applicant.monthlyHousingExpense());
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

        int requestedMarkupBps = toBasisPoints(requestedMarkup);
        int discountBps = toBasisPoints(discretionaryDiscount);
        DealerReserveCalculationRequest request = new DealerReserveCalculationRequest(
            applicationId,
            principal,
            tenor,
            determineBuyRate(tier),
            requestedMarkupBps,
            discountBps
        );
        DealerReserveDetails reserve = dealerClient.post()
            .uri("/api/v1/dealers/{dealerId}/reserve", dealerId)
            .body(request)
            .retrieve()
            .body(DealerReserveDetails.class);
        if (reserve == null) {
            throw new IllegalStateException("Dealer service returned an empty reserve calculation");
        }
        return reserve;
    }

    private int toBasisPoints(BigDecimal rate) {
        return (rate == null ? BigDecimal.ZERO : rate.max(BigDecimal.ZERO))
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .intValueExact();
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

    public DecisionRenderedPayload reevaluateIncomeCapacity(
        DecisionRenderedPayload currentSnapshot,
        BigDecimal verifiedMonthlyIncome,
        BigDecimal undisclosedMonthlyDebt,
        BigDecimal variancePercentage) {

        if (verifiedMonthlyIncome == null || verifiedMonthlyIncome.compareTo(BigDecimal.ZERO) <= 0) {
            return currentSnapshot;
        }

        BigDecimal monthlyPayment = currentSnapshot.dealerReserve() != null
            ? currentSnapshot.dealerReserve().contractMonthlyPayment()
            : BigDecimal.ZERO;

        // Back out prior monthly debt from existing DTI if bureau/housing breakdown isn't passed separately,
        // or recompute PTI directly and flag for manual review if variance > 10%
        BigDecimal updatedPti = monthlyPayment
            .divide(verifiedMonthlyIncome, 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(100))
            .setScale(2, RoundingMode.HALF_UP);

        List<String> updatedReasons = new ArrayList<>(
            currentSnapshot.adverseActionReasons() != null ? currentSnapshot.adverseActionReasons() : List.of()
        );
        List<String> updatedStips = new ArrayList<>(
            currentSnapshot.requiredStipulations() != null ? currentSnapshot.requiredStipulations() : List.of()
        );

        boolean needsManualReview = false;
        if (variancePercentage != null && variancePercentage.abs().compareTo(BigDecimal.valueOf(10.00)) > 0) {
            updatedReasons.add("INCOME_VARIANCE_EXCEEDED: Verified income variance of " + variancePercentage + "% exceeds 10% tolerance");
            needsManualReview = true;
        }
        if (updatedPti.compareTo(BigDecimal.valueOf(15.00)) > 0) {
            updatedReasons.add("ELEVATED_PTI_POST_VERIFICATION: Verified PTI of " + updatedPti + "% exceeds 15% guideline");
            needsManualReview = true;
        }
        if (undisclosedMonthlyDebt != null && undisclosedMonthlyDebt.compareTo(BigDecimal.ZERO) > 0) {
            if (!updatedStips.contains("UNDISCLOSED_DEBT_VERIFICATION")) {
                updatedStips.add("UNDISCLOSED_DEBT_VERIFICATION");
            }
            needsManualReview = true;
        }

        ApplicationStatus nextStatus = (needsManualReview && currentSnapshot.decisionStatus() == ApplicationStatus.DECIDED_APPROVED)
            ? ApplicationStatus.PENDING_MANUAL_REVIEW
            : currentSnapshot.decisionStatus();

        return new DecisionRenderedPayload(
            currentSnapshot.applicationId(),
            nextStatus,
            currentSnapshot.creditTier(),
            currentSnapshot.creditScore(),
            currentSnapshot.primaryCreditScore(),
            currentSnapshot.coApplicantCreditScore(),
            currentSnapshot.approvedAmount(),
            currentSnapshot.buyRate(),
            currentSnapshot.contractApr(),
            currentSnapshot.ltvRatio(),
            currentSnapshot.dtiRatio(),
            updatedPti,
            updatedStips,
            updatedReasons,
            currentSnapshot.counterOffer(),
            currentSnapshot.dealerReserve(),
            currentSnapshot.complianceCheckResult(),
            Instant.now(),
            currentSnapshot.evaluatedScenarioId(),
            currentSnapshot.coApplicantCreditScores(),
            currentSnapshot.householdExposureAtDecision(),
            currentSnapshot.kycVerificationStatus()
        );
    }
}
