package com.autolos.contracts.events;

import java.time.Instant;

public record TitleSlaBreachedPayload(
        String loanId,
        String dealerId,
        String vin,
        Instant breachedAt
) {}
