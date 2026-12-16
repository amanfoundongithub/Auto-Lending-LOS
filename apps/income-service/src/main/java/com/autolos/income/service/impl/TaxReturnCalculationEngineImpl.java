package com.autolos.income.service.impl;

import com.autolos.income.service.TaxReturnCalculationEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class TaxReturnCalculationEngineImpl implements TaxReturnCalculationEngine {

    private static final BigDecimal DECLINE_THRESHOLD = new BigDecimal("0.90");

    @Override
    public BigDecimal calculateQualifyingMonthly(
        BigDecimal year1NetIncome,
        BigDecimal year1DepreciationAddBack,
        BigDecimal year2NetIncome,
        BigDecimal year2DepreciationAddBack
    ) {

        BigDecimal adjustedYear1 = year1NetIncome.add(year1DepreciationAddBack);
        BigDecimal adjustedYear2 = year2NetIncome.add(year2DepreciationAddBack);

        // If Year 2 dropped more than 10% below Year 1, use only the lower Year 2 income
        if (adjustedYear1.compareTo(BigDecimal.ZERO) > 0
            && adjustedYear2.compareTo(adjustedYear1.multiply(DECLINE_THRESHOLD)) < 0) {
            return adjustedYear2.divide(new BigDecimal("12"), 2, RoundingMode.HALF_UP);
        }

        // Otherwise average 24 months
        return adjustedYear1.add(adjustedYear2)
            .divide(new BigDecimal("24"), 2, RoundingMode.HALF_UP);

    }

}
