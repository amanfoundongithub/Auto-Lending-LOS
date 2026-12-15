package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

public record RecourseClawbackPayload(
        String loanId,
        String dealerId,
        BigDecimal clawbackAmount,
        Instant triggeredAt
) {}
