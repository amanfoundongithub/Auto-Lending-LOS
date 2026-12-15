package com.autolos.contracts.events;

import java.time.Instant;
import java.util.List;

public record CustomerMergedPayload(
    String survivingCustomerId,
    String duplicateCustomerId,
    String auditReason,
    List<String> applicationIds,
    Instant mergedAt
) {
    public CustomerMergedPayload {
        applicationIds = applicationIds == null ? List.of() : List.copyOf(applicationIds);
    }
}
