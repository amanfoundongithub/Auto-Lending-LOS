package com.autolos.decision.dealerReserve;

import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.CreditTier;

import java.math.BigDecimal;

public interface DealerReserveService {
    DealerReserveDetails calculateDealerReserve(
        String applicationId,
        String dealerId,
        CreditTier tier,
        int tenor,
        BigDecimal principal,
        BigDecimal requestedMarkup,
        BigDecimal discretionaryDiscount);
}
