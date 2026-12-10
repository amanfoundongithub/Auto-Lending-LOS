package com.autolos.dealer.service;

import com.autolos.contracts.dto.DealerProfileDto;
import com.autolos.contracts.enums.DealerTier;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class DealerProgramRegistry {
    private final Map<String, DealerProfileDto> registry = new ConcurrentHashMap<>();

    public DealerProgramRegistry() {
        register(profile("DEALER-PLATINUM", "Apex Motor Group - National", DealerTier.PLATINUM,
                "0.012", false));
        register(profile("DEALER-GOLD", "Premier Metro Auto Mall", DealerTier.GOLD,
                "0.021", false));
        register(profile("DEALER-RESTRICTED", "Subprime Lot Direct", DealerTier.RESTRICTED,
                "0.065", true));
    }

    private DealerProfileDto profile(String id, String name, DealerTier tier, String epd, boolean restricted) {
        return new DealerProfileDto(id, name, tier, new BigDecimal(epd), restricted,
                tier.getBuyRateAdjustment(), tier.getDealerSplitRatio(), tier.getMaxMarkupCap());
    }

    public DealerProfileDto getProfile(String dealerId) {
        return registry.computeIfAbsent(dealerId, id -> profile(id,
                "Independent Dealership (" + id + ")", DealerTier.STANDARD, "0", false));
    }

    public void register(DealerProfileDto profile) {
        registry.put(profile.dealerId(), profile);
    }

    public List<DealerProfileDto> getProfiles() {
        return List.copyOf(registry.values());
    }
}
