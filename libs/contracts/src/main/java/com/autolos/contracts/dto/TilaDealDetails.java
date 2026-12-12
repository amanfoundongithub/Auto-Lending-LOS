package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.util.List;

/** Deal inputs used to itemize the TILA amount financed. */
public record TilaDealDetails(
        BigDecimal cashPrice,
        BigDecimal downPayment,
        BigDecimal tradeInAllowance,
        BigDecimal tradeInPayoff,
        BigDecimal gapInsuranceAmount,
        BigDecimal warrantyAmount,
        List<TilaFeeDto> fees) {

    public TilaDealDetails {
        fees = fees == null ? List.of() : List.copyOf(fees);
    }

    public BigDecimal netTradeEquity() {
        BigDecimal allowance = tradeInAllowance == null ? BigDecimal.ZERO : tradeInAllowance;
        BigDecimal payoff = tradeInPayoff == null ? BigDecimal.ZERO : tradeInPayoff;
        return allowance.subtract(payoff);
    }
}
