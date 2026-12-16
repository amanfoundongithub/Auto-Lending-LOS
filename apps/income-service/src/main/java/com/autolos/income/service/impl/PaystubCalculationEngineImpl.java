package com.autolos.income.service.impl;

import com.autolos.income.models.PaystubCalcResult;
import com.autolos.income.models.VerifyPaystubRequest;
import com.autolos.income.service.PaystubCalculationEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class PaystubCalculationEngineImpl implements PaystubCalculationEngine {

    private static final BigDecimal MONTHS_IN_YEAR = new BigDecimal("12");
    private static final BigDecimal VARIABLE_INCOME_HAIRCUT = new BigDecimal("0.50");

    @Override
    public PaystubCalcResult calculate(VerifyPaystubRequest request) {

        BigDecimal periodsPerYear = request.payFrequency().getPeriodsPerYear();
        BigDecimal annualizedBase = request.periodBaseGross().multiply(periodsPerYear);
        BigDecimal monthlyFromPeriod = annualizedBase.divide(MONTHS_IN_YEAR, 2, RoundingMode.HALF_UP);

        long daysElapsed = ChronoUnit.DAYS.between(
            request.payPeriodEndDate().withDayOfYear(1),
            request.payPeriodEndDate()
        ) + 1;

        BigDecimal elapsedMonths = BigDecimal.valueOf(Math.max(daysElapsed, 1))
            .divide(new BigDecimal("30.4375"), 4, RoundingMode.HALF_UP);

        BigDecimal ytdMonthlyRunRate = request.ytdGrossEarnings()
            .divide(elapsedMonths, 2, RoundingMode.HALF_UP);

        BigDecimal verifiedBaseMonthly = monthlyFromPeriod.min(ytdMonthlyRunRate);

        BigDecimal annualizedVariable = request.periodVariableGross() != null
            ? request.periodVariableGross().multiply(periodsPerYear)
            : BigDecimal.ZERO;
        BigDecimal verifiedVariableMonthly = annualizedVariable
            .divide(MONTHS_IN_YEAR, 2, RoundingMode.HALF_UP)
            .multiply(VARIABLE_INCOME_HAIRCUT)
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal qualifyingTotal = verifiedBaseMonthly.add(verifiedVariableMonthly);

        String note = ytdMonthlyRunRate.compareTo(monthlyFromPeriod) < 0
            ? "Capped base income at YTD run-rate (" + ytdMonthlyRunRate + " < period annualized " + monthlyFromPeriod + ")"
            : "Verified via period gross (" + monthlyFromPeriod + ") + 50% haircut variable (" + verifiedVariableMonthly + ")";

        return new PaystubCalcResult(
            verifiedBaseMonthly,
            verifiedVariableMonthly,
            qualifyingTotal,
            note
        );

    }

}
