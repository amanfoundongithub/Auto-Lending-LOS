package com.autolos.contracts.events;

import java.time.Instant;

public record SubmissionDealerDetails(
    String dealerId,
    String branchCode,
    String dealerTierAtSubmission,
    float maxMarkupBpsAtSubmission,
    float reserveSplitPercentAtSubmission,
    String salesPersonId,
    String channel,
    Instant capturedAt
) {}
