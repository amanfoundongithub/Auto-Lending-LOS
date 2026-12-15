package com.autolos.contracts.enums;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum DealerTier {
    PLATINUM(
        new BigDecimal("-0.25"),   // 25 bps buy-rate concession
        new BigDecimal("0.80"),    // 80% dealer reserve split
        new BigDecimal("2.50"),    // Max markup cap (<= 72 months)
        new BigDecimal("2.00"),    // Max markup cap (75-84 months)
        new BigDecimal("125.00"),  // Max advance LTV % (New)
        new BigDecimal("115.00"),  // Max advance LTV % (Used)
        new BigDecimal("15.00"),   // Max back-end ancillary % of vehicle value
        new BigDecimal("1.00"),    // 1.00% holdback reserve
        new BigDecimal("7500.00")  // Flat origination fee bonus
    ),
    GOLD(
        BigDecimal.ZERO,           // Standard buy-rate
        new BigDecimal("0.75"),    // 75% dealer reserve split
        new BigDecimal("2.00"),    // Max markup cap (<= 72 months)
        new BigDecimal("1.50"),    // Max markup cap (75-84 months)
        new BigDecimal("120.00"),  // Max advance LTV % (New)
        new BigDecimal("110.00"),  // Max advance LTV % (Used)
        new BigDecimal("15.00"),   // Max back-end ancillary %
        new BigDecimal("2.00"),    // 2.00% holdback reserve
        new BigDecimal("5000.00")
    ),
    STANDARD(
        BigDecimal.ZERO,           // Standard buy-rate
        new BigDecimal("0.70"),    // 70% dealer reserve split
        new BigDecimal("1.50"),    // Max markup cap (<= 72 months)
        new BigDecimal("1.25"),    // Max markup cap (75-84 months)
        new BigDecimal("110.00"),  // Max advance LTV % (New)
        new BigDecimal("105.00"),  // Max advance LTV % (Used)
        new BigDecimal("12.00"),   // Max back-end ancillary %
        new BigDecimal("3.00"),    // 3.00% holdback reserve
        new BigDecimal("2500.00")
    ),
    RESTRICTED(
        new BigDecimal("0.50"),    // 50 bps risk surcharge
        BigDecimal.ZERO,           // 0% dealer reserve participation
        BigDecimal.ZERO,           // 0.00% markup permitted (<= 72 months)
        BigDecimal.ZERO,           // 0.00% markup permitted (75-84 months)
        new BigDecimal("100.00"),  // Max advance LTV % (New)
        new BigDecimal("95.00"),   // Max advance LTV % (Used)
        new BigDecimal("5.00"),    // Max back-end ancillary %
        new BigDecimal("5.00"),    // 5.00% holdback reserve
        BigDecimal.ZERO
    );

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BigDecimal buyRateAdjustment;
    private final BigDecimal dealerSplitRatio;
    private final BigDecimal maxMarkupCap;
    private final BigDecimal maxMarkupCapExtendedTerm;
    private final BigDecimal maxLtvNewPercent;
    private final BigDecimal maxLtvUsedPercent;
    private final BigDecimal maxBackEndPercent;
    private final BigDecimal holdbackReservePercent;
    private final BigDecimal flatOriginationFee;

    DealerTier(
        BigDecimal buyRateAdjustment,
        BigDecimal dealerSplitRatio,
        BigDecimal maxMarkupCap,
        BigDecimal maxMarkupCapExtendedTerm,
        BigDecimal maxLtvNewPercent,
        BigDecimal maxLtvUsedPercent,
        BigDecimal maxBackEndPercent,
        BigDecimal holdbackReservePercent,
        BigDecimal flatOriginationFee
    ) {
        this.buyRateAdjustment = buyRateAdjustment;
        this.dealerSplitRatio = dealerSplitRatio;
        this.maxMarkupCap = maxMarkupCap;
        this.maxMarkupCapExtendedTerm = maxMarkupCapExtendedTerm;
        this.maxLtvNewPercent = maxLtvNewPercent;
        this.maxLtvUsedPercent = maxLtvUsedPercent;
        this.maxBackEndPercent = maxBackEndPercent;
        this.holdbackReservePercent = holdbackReservePercent;
        this.flatOriginationFee = flatOriginationFee;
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

    public BigDecimal getMaxMarkupCapExtendedTerm() {
        return maxMarkupCapExtendedTerm;
    }

    public BigDecimal getMaxLtvNewPercent() {
        return maxLtvNewPercent;
    }

    public BigDecimal getMaxLtvUsedPercent() {
        return maxLtvUsedPercent;
    }

    public BigDecimal getMaxBackEndPercent() {
        return maxBackEndPercent;
    }

    public BigDecimal getHoldbackReservePercent() {
        return holdbackReservePercent;
    }

    public BigDecimal getFlatOriginationFee() {
        return flatOriginationFee;
    }

    // --- Convenience Helpers for Bps & Term-Aware Caps ---

    public int getMaxMarkupBpsStandard() {
        return maxMarkupCap.multiply(HUNDRED).intValue();
    }

    public int getMaxMarkupBpsExtendedTerm() {
        return maxMarkupCapExtendedTerm.multiply(HUNDRED).intValue();
    }

    public int getEffectiveMaxMarkupBps(int termMonths) {
        return termMonths > 72 ? getMaxMarkupBpsExtendedTerm() : getMaxMarkupBpsStandard();
    }

    public BigDecimal getReserveSplitPercent() {
        return dealerSplitRatio.multiply(HUNDRED).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isMarkupAllowed() {
        return maxMarkupCap.compareTo(BigDecimal.ZERO) > 0;
    }
}
