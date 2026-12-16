package com.autolos.income.service;

import java.math.BigDecimal;

public interface TaxReturnCalculationEngine {

    BigDecimal calculateQualifyingMonthly(BigDecimal year1NetIncome,
                                          BigDecimal year1DepreciationAddBack,
                                          BigDecimal year2NetIncome,
                                          BigDecimal year2DepreciationAddBack);
}
