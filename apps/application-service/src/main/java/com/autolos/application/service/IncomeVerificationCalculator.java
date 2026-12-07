package com.autolos.application.service;

import com.autolos.contracts.dto.IncomeVerificationResult;
import com.autolos.contracts.dto.PaystubVerificationRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class IncomeVerificationCalculator {

    private static final BigDecimal VARIANCE_TOLERANCE_THRESHOLD = BigDecimal.valueOf(10.00); // 10% maximum tolerance

    public IncomeVerificationResult calculate(BigDecimal statedMonthlyIncome, PaystubVerificationRequest req) {
        // 1. Pay-Period Annualized Monthly Gross: (Period Gross * Periods Per Year) / 12
        int periodsPerYear = req.payFrequency().getPeriodsPerYear();
        BigDecimal projectedAnnual = req.periodGrossAmount().multiply(BigDecimal.valueOf(periodsPerYear));
        BigDecimal projectedMonthlyGross = projectedAnnual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        // 2. YTD Run-Rate Extrapolation: (YTD Gross / Days in Year) * 365 / 12
        LocalDate endDate = req.periodEndDate();
        int dayOfYear = Math.max(endDate.getDayOfYear(), 1);
        int totalDaysInYear = endDate.isLeapYear() ? 366 : 365;

        BigDecimal dailyRunRate = req.ytdGrossAmount().divide(BigDecimal.valueOf(dayOfYear), 6, RoundingMode.HALF_UP);
        BigDecimal ytdAnnualized = dailyRunRate.multiply(BigDecimal.valueOf(totalDaysInYear));
        BigDecimal ytdMonthlyGross = ytdAnnualized.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        // Policy: Conservatively take the lesser of projected monthly and YTD run-rate
        BigDecimal verifiedMonthlyGross = projectedMonthlyGross.min(ytdMonthlyGross);

        // 3. Variance Math: ((Stated - Verified) / Stated) * 100
        BigDecimal variancePercentage = BigDecimal.ZERO;
        boolean toleranceExceeded = false;

        if (statedMonthlyIncome != null && statedMonthlyIncome.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal shortfall = statedMonthlyIncome.subtract(verifiedMonthlyGross);
            if (shortfall.compareTo(BigDecimal.ZERO) > 0) {
                variancePercentage = shortfall
                        .divide(statedMonthlyIncome, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(2, RoundingMode.HALF_UP);

                toleranceExceeded = variancePercentage.compareTo(VARIANCE_TOLERANCE_THRESHOLD) > 0;
            }
        }

        String verificationStatus = toleranceExceeded ? "VARIANCE_EXCEEDED" : "VERIFIED";
        String dispositionAction = toleranceExceeded ? "ROUTED_TO_MANUAL_REVIEW" : "CLEARED";

        return new IncomeVerificationResult(
                req.applicantType() != null ? req.applicantType() : "PRIMARY",
                req.employerName(),
                statedMonthlyIncome,
                projectedMonthlyGross,
                ytdMonthlyGross,
                verifiedMonthlyGross,
                variancePercentage,
                toleranceExceeded,
                verificationStatus,
                dispositionAction,
                Instant.now()
        );
    }
}