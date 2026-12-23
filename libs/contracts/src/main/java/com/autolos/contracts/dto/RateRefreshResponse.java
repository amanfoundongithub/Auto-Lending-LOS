package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record RateRefreshResponse(
    BigDecimal buyRate,
    BigDecimal contractApr,
    DealerReserveDetails dealerReserve
) {}
