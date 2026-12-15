package com.autolos.contracts.events;

import java.time.Instant;

public record DealerAutoSuspendedPayload(
        String dealerId,
        String reason,
        Instant suspendedAt
) {}
