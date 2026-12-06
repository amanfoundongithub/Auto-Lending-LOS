package com.autolos.document.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class TilaDisclosureCalculator {

    public record TilaSchedule(
            BigDecimal amountFinanced,
            BigDecimal contractApr,
            BigDecimal monthlyPayment,
            BigDecimal financeCharge,
            BigDecimal totalOfPayments,
            int tenorMonths) {}

    public TilaSchedule calculate(BigDecimal principal, BigDecimal annualRatePercent, int tenorMonths) {
        if (principal == null || annualRatePercent == null || tenorMonths <= 0) {
            throw new IllegalArgumentException("Invalid input for amortization calculation");
        }

        // monthly rate r = (APR / 100) / 12
        BigDecimal monthlyRate = annualRatePercent
                .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)
                .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

        BigDecimal monthlyPayment;
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            monthlyPayment = principal.divide(BigDecimal.valueOf(tenorMonths), 2, RoundingMode.HALF_UP);
        } else {
            // formula: P * [ r(1+r)^n ] / [ (1+r)^n - 1 ]
            BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate);
            BigDecimal onePlusRPowN = onePlusR.pow(tenorMonths, MathContext.DECIMAL64);
            BigDecimal numerator = monthlyRate.multiply(onePlusRPowN);
            BigDecimal denominator = onePlusRPowN.subtract(BigDecimal.ONE);
            monthlyPayment = principal.multiply(numerator.divide(denominator, 10, RoundingMode.HALF_UP))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal totalOfPayments = monthlyPayment.multiply(BigDecimal.valueOf(tenorMonths)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal financeCharge = totalOfPayments.subtract(principal).setScale(2, RoundingMode.HALF_UP);

        return new TilaSchedule(
                principal.setScale(2, RoundingMode.HALF_UP),
                annualRatePercent.setScale(2, RoundingMode.HALF_UP),
                monthlyPayment,
                financeCharge,
                totalOfPayments,
                tenorMonths);
    }
}