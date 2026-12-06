package com.autolos.decision.models;

import java.math.BigDecimal;
import com.autolos.contracts.dto.DealerReserveDetails;

public record RateRefreshResponse(
        BigDecimal buyRate,
        BigDecimal contractApr,
        DealerReserveDetails dealerReserve
) {}
