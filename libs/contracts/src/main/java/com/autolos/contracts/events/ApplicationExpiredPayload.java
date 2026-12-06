package com.autolos.contracts.events;

import java.time.Instant;

public record ApplicationExpiredPayload(
        String applicationId,
        String dealerId,
        String reason,
        Instant expiredAt
) {}