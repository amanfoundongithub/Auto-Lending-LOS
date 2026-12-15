package com.autolos.application.calculator.impl;

import com.autolos.application.calculator.DeskingCalculator;
import com.autolos.application.domain.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DeskingCalculatorImpl implements DeskingCalculator {

    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");

    @Override
    public DealerOptionDetails calculate(DealerOptionDetails deal, ApplicationDocument application) {

        BigDecimal sellingPrice = deal.getVehicleSellingPrice();
        BigDecimal cashDown = deal.getCashDownPayment();
        BigDecimal docFee = deal.getDocumentationFee();
        BigDecimal regTaxFee = deal.getRegistrationAndTaxFee();

        // Set net trade from equity
        BigDecimal netTradeInEquity = getNetTradeInEquity(deal.getTradeInDetails());
        deal.setNetTradeInEquity(netTradeInEquity);

        // Get ancillary products
        List<AncillaryProductDetails> ancillaryProductList = deal.getAncillaryProductRecords();
        BigDecimal totalAncillaryAmount = ancillaryProductList.stream()
            .map(AncillaryProductDetails::getPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
        deal.setTotalAncillaryAmount(totalAncillaryAmount);

        // Get total financed value
        BigDecimal netAmountFinanced = sellingPrice
            .add(docFee)
            .add(regTaxFee)
            .add(totalAncillaryAmount)
            .subtract(cashDown)
            .subtract(netTradeInEquity)
            .setScale(2, RoundingMode.HALF_UP);
        deal.setNetAmountFinanced(netAmountFinanced);

        // Set monthly amount paid
        int termMonths = deal.getRequestedTermMonths();
        BigDecimal apr = zeroIfNull(deal.getDealerProposedApr());
        BigDecimal estimatedMonthlyPayment = calculateMonthlyPayment(netAmountFinanced, apr, termMonths);
        deal.setEstimatedMonthlyPayment(estimatedMonthlyPayment);

        // LTV
        BigDecimal collateralBasis = resolveCollateralBasis(application, sellingPrice);
        BigDecimal preliminaryLtvPercent = computePercent(netAmountFinanced, collateralBasis);
        deal.setPreliminaryLtvPercent(preliminaryLtvPercent);

        // PTI & DTI
        BigDecimal combinedGrossIncome = resolveCombinedGrossMonthlyIncome(application);
        BigDecimal combinedHousingExpense = resolveCombinedHousingPayment(application);

        // PTI
        BigDecimal preliminaryPtiPercent = computePercent(estimatedMonthlyPayment, combinedGrossIncome);
        deal.setPreliminaryPtiPercent(preliminaryPtiPercent);

        // DTI
        BigDecimal preliminaryDtiPercent = computePercent(
            estimatedMonthlyPayment.add(combinedHousingExpense),
            combinedGrossIncome
        );
        deal.setPreliminaryDtiPercent(preliminaryDtiPercent);
        return deal;
    }

    private BigDecimal getNetTradeInEquity(TradeInDetails details) {
        if (details == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal allowance = zeroIfNull(details.getAllowanceAmount()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal payoff = zeroIfNull(details.getPayoffAmount()).setScale(2, RoundingMode.HALF_UP);
        return allowance.subtract(payoff).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateMonthlyPayment(BigDecimal principal, BigDecimal annualAprPercent, int termMonths) {
        if (principal.compareTo(BigDecimal.ZERO) <= 0 || termMonths <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // Zero-APR promotional financing fallback
        if (annualAprPercent.compareTo(BigDecimal.ZERO) <= 0) {
            return principal.divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP);
        }

        BigDecimal monthlyRate = annualAprPercent
            .divide(HUNDRED, MC)
            .divide(TWELVE, MC);

        BigDecimal onePlusRPowerN = BigDecimal.ONE.add(monthlyRate, MC).pow(termMonths, MC);
        BigDecimal numerator = principal.multiply(monthlyRate, MC).multiply(onePlusRPowerN, MC);
        BigDecimal denominator = onePlusRPowerN.subtract(BigDecimal.ONE, MC);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveCollateralBasis(ApplicationDocument application, BigDecimal fallbackSellingPrice) {
        if (application != null && application.getVehicleDetails() != null) {
            if(application.getVehicleDetails().getVerifiedBookValue() != null) {
                return application.getVehicleDetails().getVerifiedBookValue();
            }
            if (application.getVehicleDetails().getMsrp() != null) {
                return application.getVehicleDetails().getMsrp();
            }
        }
        return fallbackSellingPrice;
    }

    private BigDecimal computePercent(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return null; // Unknown ratio until income or vehicle value is added to the draft
        }
        return numerator
            .multiply(HUNDRED, MC)
            .divide(denominator, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveCombinedGrossMonthlyIncome(ApplicationDocument application) {
        if (application == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = applicantIncome(application.getPrimaryApplicant());
        if (application.getCoApplicants() != null) {
            for (ApplicantDetails co : application.getCoApplicants()) {
                total = total.add(applicantIncome(co));
            }
        }
        return total;
    }

    private BigDecimal resolveCombinedHousingPayment(ApplicationDocument application) {
        if (application == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = application.getPrimaryApplicant() != null
            ? zeroIfNull(application.getPrimaryApplicant().getMonthlyHousingPayment())
            : BigDecimal.ZERO;
        if (application.getCoApplicants() != null) {
            for (ApplicantDetails co : application.getCoApplicants()) {
                total = total.add(zeroIfNull(co.getMonthlyHousingPayment()));
            }
        }
        return total;
    }

    private BigDecimal applicantIncome(ApplicantDetails applicant) {
        if (applicant == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal base = applicant.getEmployment().getVerifiedGrossMonthlyIncome() != null
            ? applicant.getEmployment().getVerifiedGrossMonthlyIncome()
            : zeroIfNull(applicant.getEmployment().getStatedGrossMonthlyIncome());
        return base.add(zeroIfNull(applicant.getEmployment().getOtherMonthlyIncome()));
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

}
