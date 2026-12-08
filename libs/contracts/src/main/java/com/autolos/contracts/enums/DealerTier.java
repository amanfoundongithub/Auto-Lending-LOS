package com.autolos.contracts.enums;

import java.math.BigDecimal;

public enum DealerTier {
    PLATINUM(
            new BigDecimal("-0.25"), // 25 bps buy-rate concession
            new BigDecimal("0.80"),  // 80% dealer reserve split
            new BigDecimal("2.50")   // Max discretionary markup cap
    ),
    GOLD(
            BigDecimal.ZERO,         // Standard buy-rate
            new BigDecimal("0.75"),  // 75% dealer reserve split
            new BigDecimal("2.00")
    ),
    STANDARD(
            BigDecimal.ZERO,         // Standard buy-rate
            new BigDecimal("0.70"),  // 70% dealer reserve split
            new BigDecimal("1.50")
    ),
    RESTRICTED(
            new BigDecimal("0.50"),  // 50 bps risk surcharge
            BigDecimal.ZERO,         // 0% dealer reserve participation
            BigDecimal.ZERO          // 0.00% markup permitted
    );

    private final BigDecimal buyRateAdjustment;
    private final BigDecimal dealerSplitRatio;
    private final BigDecimal maxMarkupCap;

    DealerTier(BigDecimal buyRateAdjustment, BigDecimal dealerSplitRatio, BigDecimal maxMarkupCap) {
        this.buyRateAdjustment = buyRateAdjustment;
        this.dealerSplitRatio = dealerSplitRatio;
        this.maxMarkupCap = maxMarkupCap;
    }

    public BigDecimal getBuyRateAdjustment() {
        return buyRateAdjustment;
    }

    public BigDecimal getDealerSplitRatio() {
        return dealerSplitRatio;
    }

    public BigDecimal getMaxMarkupCap() {
        return maxMarkupCap;
    }
}