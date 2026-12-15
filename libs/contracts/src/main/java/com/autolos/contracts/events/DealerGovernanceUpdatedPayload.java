package com.autolos.contracts.events;

import com.autolos.contracts.enums.DealerTier;
import java.time.Instant;

public record DealerGovernanceUpdatedPayload(
        String dealerId,
        String status,
        DealerTier tier,
        String auditReason,
        Instant updatedAt
) {}
