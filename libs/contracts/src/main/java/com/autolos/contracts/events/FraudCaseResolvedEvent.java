package com.autolos.contracts.events;

import com.autolos.contracts.enums.FraudDisposition;

import java.time.Instant;

public record FraudCaseResolvedEvent(
    String eventId,
    String applicationId,
    String caseId,
    FraudDisposition resolution, // FALSE_POSITIVE or CONFIRMED_FRAUD
    boolean fundingBlocked,
    boolean entityBlacklisted,
    String resolvedByUserId,
    Instant occurredAt
) {}
