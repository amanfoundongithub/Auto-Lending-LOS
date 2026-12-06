package com.autolos.contracts.events;

import java.time.Instant;

public record AdverseActionGeneratedPayload(
        String applicationId,
        String adverseActionNoticeId,
        String documentDownloadUri,
        Instant generatedAt
    ) {}