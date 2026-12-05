package com.autolos.decision.service;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class UnderwritingEngine {

    private final BigDecimal maxLtv;
    private final BigDecimal maxDti;
    private final BigDecimal maxPti;
    private final BigDecimal minIncome;
    private final int maxVehicleAgeYears;

    public UnderwritingEngine(
            @Value("${underwriting.max-ltv-percentage:125.00}") BigDecimal maxLtv,
            @Value("${underwriting.max-dti-percentage:50.00}") BigDecimal maxDti,
            @Value("${underwriting.max-pti-percentage:20.00}") BigDecimal maxPti,
            @Value("${underwriting.min-gross-monthly-income:1800.00}") BigDecimal minIncome,
            @Value("${underwriting.max-vehicle-age-years:10}") int maxVehicleAgeYears) {
        this.maxLtv = maxLtv;
        this.maxDti = maxDti;
        this.maxPti = maxPti;
        this.minIncome = minIncome;
        this.maxVehicleAgeYears = maxVehicleAgeYears;
    }

    public DecisionRenderedPayload evaluate(ApplicationSubmittedPayload payload) {
        ApplicantDto applicant = payload.primaryApplicant();
        VehicleDto vehicle = payload.vehicle();
        DealStructureDto deal = payload.dealStructure();

        List<String> knockoutReasons = new ArrayList<>();
        List<String> requiredStipulations = new ArrayList<>();

        // 1. Hard Knockout: Minimum Gross Income
        if (applicant.monthlyGrossIncome().compareTo(minIncome) < 0) {
            knockoutReasons.add("Gross monthly income below minimum threshold of $" + minIncome);
        }

        // 2. Hard Knockout: Vehicle Age
        int currentYear = Year.now().getValue();
        if (currentYear - vehicle.year() > maxVehicleAgeYears) {
            knockoutReasons.add("Vehicle age exceeds maximum allowed policy of " + maxVehicleAgeYears + " years");
        }

        // 3. Ratio Calculations
        // Total Financed = Requested Loan Amount + GAP + Warranty
        BigDecimal totalFinanced = deal.requestedLoanAmount()
                .add(deal.gapInsuranceAmount() != null ? deal.gapInsuranceAmount() : BigDecimal.ZERO)
                .add(deal.warrantyAmount() != null ? deal.warrantyAmount() : BigDecimal.ZERO);

        // LTV = (Total Financed / Vehicle Purchase Price) * 100
        BigDecimal ltvRatio = totalFinanced
                .multiply(BigDecimal.valueOf(100))
                .divide(vehicle.purchasePrice(), 2, RoundingMode.HALF_UP);

        if (ltvRatio.compareTo(maxLtv) > 0) {
            knockoutReasons.add("Loan-to-Value (LTV) of " + ltvRatio + "% exceeds max policy limit of " + maxLtv + "%");
        }

        // Synthetic Credit Score Stub (Replaceable by credit-service Tradeline pull)
        int simulatedScore = 710;
        CreditTier creditTier = determineTier(simulatedScore);

        // Pricing Matrix (Buy Rate based on credit tier)
        BigDecimal buyRate = determineBuyRate(creditTier);
        BigDecimal contractApr = buyRate.add(deal.dealerMarkupRate() != null ? deal.dealerMarkupRate() : BigDecimal.ZERO);

        // Estimated Monthly Payment = P * (r / (1 - (1 + r)^-n)) approx using simple amortized estimate
        BigDecimal monthlyRate = contractApr.divide(BigDecimal.valueOf(1200), 6, RoundingMode.HALF_UP);
        BigDecimal estimatedPayment = calculateMonthlyPayment(totalFinanced, monthlyRate, deal.tenorMonths());

        // PTI = (Estimated Monthly Auto Payment / Monthly Gross Income) * 100
        BigDecimal ptiRatio = estimatedPayment
                .multiply(BigDecimal.valueOf(100))
                .divide(applicant.monthlyGrossIncome(), 2, RoundingMode.HALF_UP);

        if (ptiRatio.compareTo(maxPti) > 0) {
            knockoutReasons.add("Payment-to-Income (PTI) of " + ptiRatio + "% exceeds max policy limit of " + maxPti + "%");
        }

        // DTI = ((Housing Expense + Auto Payment) / Monthly Gross Income) * 100
        BigDecimal totalMonthlyDebt = applicant.monthlyHousingExpense().add(estimatedPayment);
        BigDecimal dtiRatio = totalMonthlyDebt
                .multiply(BigDecimal.valueOf(100))
                .divide(applicant.monthlyGrossIncome(), 2, RoundingMode.HALF_UP);

        if (dtiRatio.compareTo(maxDti) > 0) {
            knockoutReasons.add("Debt-to-Income (DTI) of " + dtiRatio + "% exceeds max policy limit of " + maxDti + "%");
        }

        // 4. Determine Final State & Stipulations
        ApplicationStatus decisionStatus;
        if (!knockoutReasons.isEmpty()) {
            decisionStatus = ApplicationStatus.DECIDED_DECLINED;
        } else if (ltvRatio.compareTo(BigDecimal.valueOf(100)) > 0 || creditTier == CreditTier.NEAR_PRIME) {
            decisionStatus = ApplicationStatus.DECIDED_CONDITIONALLY_APPROVED;
            requiredStipulations.add("PROOF_OF_INCOME_RECENT_PAYSTUB");
            requiredStipulations.add("PROOF_OF_RESIDENCE_UTILITY_BILL");
        } else {
            decisionStatus = ApplicationStatus.DECIDED_APPROVED;
            requiredStipulations.add("PROOF_OF_FULL_COVERAGE_INSURANCE");
        }

        return new DecisionRenderedPayload(
                payload.applicationId(),
                payload.dealerId(),
                payload.customerId(),
                decisionStatus,
                creditTier,
                simulatedScore,
                totalFinanced,
                buyRate,
                contractApr,
                ltvRatio,
                dtiRatio,
                ptiRatio,
                requiredStipulations,
                knockoutReasons);
    }

    private CreditTier determineTier(int score) {
        if (score >= 740) return CreditTier.SUPER_PRIME;
        if (score >= 680) return CreditTier.PRIME;
        if (score >= 620) return CreditTier.NEAR_PRIME;
        if (score >= 580) return CreditTier.SUBPRIME;
        return CreditTier.DEEP_SUBPRIME;
    }

    private BigDecimal determineBuyRate(CreditTier tier) {
        return switch (tier) {
            case SUPER_PRIME -> new BigDecimal("5.49");
            case PRIME -> new BigDecimal("6.99");
            case NEAR_PRIME -> new BigDecimal("9.49");
            case SUBPRIME -> new BigDecimal("13.99");
            case DEEP_SUBPRIME -> new BigDecimal("18.99");
        };
    }

    private BigDecimal calculateMonthlyPayment(BigDecimal principal, BigDecimal monthlyRate, int months) {
        double p = principal.doubleValue();
        double r = monthlyRate.doubleValue();
        if (r == 0) return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        double payment = (p * r * Math.pow(1 + r, months)) / (Math.pow(1 + r, months) - 1);
        return BigDecimal.valueOf(payment).setScale(2, RoundingMode.HALF_UP);
    }
}