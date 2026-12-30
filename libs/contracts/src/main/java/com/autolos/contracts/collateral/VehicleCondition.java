package com.autolos.contracts.collateral;

import java.math.BigDecimal;
import java.util.Optional;

public enum VehicleCondition {

    NEW(new BigDecimal("1.00"), new BigDecimal("125.0"), false),
    EXTRA_CLEAN(new BigDecimal("1.05"), new BigDecimal("115.0"), false),
    CLEAN(new BigDecimal("1.00"), new BigDecimal("115.0"), false),
    AVERAGE(new BigDecimal("0.92"), new BigDecimal("105.0"), false),
    ROUGH(new BigDecimal("0.80"), new BigDecimal("95.0"), false),
    SALVAGE(BigDecimal.ZERO, BigDecimal.ZERO, true),
    FLOOD(BigDecimal.ZERO, BigDecimal.ZERO, true),
    LEMON(BigDecimal.ZERO, BigDecimal.ZERO, true);

    private final BigDecimal multiplier;
    private final BigDecimal maxLtv;
    private final boolean knockout;

    VehicleCondition(BigDecimal multiplier, BigDecimal maxLtv, boolean knockout) {
        this.multiplier = multiplier;
        this.maxLtv = maxLtv;
        this.knockout = knockout;
    }

    public BigDecimal multiplier() { return multiplier; }
    public BigDecimal maxLtv() { return maxLtv; }
    public boolean isKnockout() { return knockout; }

    public static Optional<VehicleCondition> from(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(VehicleCondition.valueOf(raw.trim().toUpperCase().replace(" ", "_")));
        } catch (IllegalArgumentException _) {
            return Optional.empty();
        }
    }
}
