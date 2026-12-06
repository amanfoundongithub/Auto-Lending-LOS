package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record TradeInDetailsDto(
        String vin,
        String make,
        String model,
        int year,
        int mileage,
        BigDecimal allowanceAmount,
        BigDecimal payoffAmount,
        String priorLienholderName,
        String priorLienholderAccountNumber) {

    public BigDecimal netEquity() {
        BigDecimal allowance = allowanceAmount != null ? allowanceAmount : BigDecimal.ZERO;
        BigDecimal payoff = payoffAmount != null ? payoffAmount : BigDecimal.ZERO;
        return allowance.subtract(payoff);
    }

    public boolean hasNegativeEquity() {
        return netEquity().compareTo(BigDecimal.ZERO) < 0;
    }

    public BigDecimal negativeEquityAmount() {
        return hasNegativeEquity() ? netEquity().abs() : BigDecimal.ZERO;
    }
}