package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CustomerExposureUpdatedPayload(
    String customerId,
    List<String> activeLoanIds,
    BigDecimal totalActiveExposure,
    Instant snapshotAt
) {
    public CustomerExposureUpdatedPayload {
        activeLoanIds = activeLoanIds == null ? List.of() : List.copyOf(activeLoanIds);
    }
}
