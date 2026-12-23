package com.autolos.decision.utils;

import com.autolos.contracts.enums.CreditTier;

import java.math.BigDecimal;

public class BuyRateUtility {

    private BuyRateUtility() {
        throw new UnsupportedOperationException("This method is not allowed!");
    }

    public static BigDecimal determineBuyRate(CreditTier tier) {
        return switch (tier) {
            case SUPER_PRIME -> BigDecimal.valueOf(5.49);
            case PRIME -> BigDecimal.valueOf(6.99);
            case NEAR_PRIME -> BigDecimal.valueOf(9.49);
            default -> BigDecimal.valueOf(13.99);
        };
    }

}
