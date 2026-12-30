package com.autolos.collateral.models;

import java.math.BigDecimal;

public record BookValueQuote(
    BigDecimal baseMsrp,
    BigDecimal baseWholesale,
    BigDecimal annualDepreciationRate,
    String source
) {}
