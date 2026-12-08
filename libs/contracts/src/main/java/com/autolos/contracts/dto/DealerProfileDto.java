package com.autolos.contracts.dto;

import com.autolos.contracts.enums.DealerTier;
import java.math.BigDecimal;

public record DealerProfileDto(
        String dealerId,
        String legalName,
        DealerTier tier,
        BigDecimal earlyPaymentDefaultRate, // e.g. 0.025 for 2.5%
        boolean onProbation,
        BigDecimal buyRateConcession,
        BigDecimal dealerReserveRatio,
        BigDecimal maxAllowedMarkup
) {}