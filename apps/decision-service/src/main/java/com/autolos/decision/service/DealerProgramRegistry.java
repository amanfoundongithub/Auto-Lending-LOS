package com.autolos.decision.service;

import com.autolos.contracts.dto.DealerProfileDto;
import com.autolos.contracts.enums.DealerTier;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class DealerProgramRegistry {

    private final Map<String, DealerProfileDto> registry = new ConcurrentHashMap<>();

    public DealerProgramRegistry() {
        // Seed default partner dealerships
        register(new DealerProfileDto(
                "DEALER-PLATINUM",
                "Apex Motor Group - National",
                DealerTier.PLATINUM,
                new BigDecimal("0.012"), // 1.2% EPD
                false,
                DealerTier.PLATINUM.getBuyRateAdjustment(),
                DealerTier.PLATINUM.getDealerSplitRatio(),
                DealerTier.PLATINUM.getMaxMarkupCap()
        ));

        register(new DealerProfileDto(
                "DEALER-GOLD",
                "Premier Metro Auto Mall",
                DealerTier.GOLD,
                new BigDecimal("0.021"),
                false,
                DealerTier.GOLD.getBuyRateAdjustment(),
                DealerTier.GOLD.getDealerSplitRatio(),
                DealerTier.GOLD.getMaxMarkupCap()
        ));

        register(new DealerProfileDto(
                "DEALER-RESTRICTED",
                "Subprime Lot Direct",
                DealerTier.RESTRICTED,
                new BigDecimal("0.065"), // 6.5% EPD -> Triggers probation
                true,
                DealerTier.RESTRICTED.getBuyRateAdjustment(),
                DealerTier.RESTRICTED.getDealerSplitRatio(),
                DealerTier.RESTRICTED.getMaxMarkupCap()
        ));
    }

    public DealerProfileDto getProfile(String dealerId) {
        return registry.computeIfAbsent(dealerId, id -> new DealerProfileDto(
                id,
                "Independent Dealership (" + id + ")",
                DealerTier.STANDARD,
                BigDecimal.ZERO,
                false,
                DealerTier.STANDARD.getBuyRateAdjustment(),
                DealerTier.STANDARD.getDealerSplitRatio(),
                DealerTier.STANDARD.getMaxMarkupCap()
        ));
    }

    public void register(DealerProfileDto profile) {
        registry.put(profile.dealerId(), profile);
    }
}