package com.autolos.contracts.dto;

import com.autolos.contracts.enums.DealerTier;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Dealer and rooftop details approved for starting an application. */
public record DealerOriginationProfileDto(
        String dealerId,
        String rooftopId,
        String legalBusinessName,
        DealerTier dealerTier,
        int maxMarkupBpsStandard,
        int maxMarkupBpsExtendedTerm,
        BigDecimal reserveSplitPercent,
        BigDecimal maxAdvanceLtvPercentNew,
        BigDecimal maxAdvanceLtvPercentUsed,
        BigDecimal maxBackEndAncillaryPercent,
        BigDecimal flatOriginationFee,
        int epoClawbackWindowDays,
        int titlePerfectionSlaDays,
        LocalDate licenseExpiryDate
) {}
