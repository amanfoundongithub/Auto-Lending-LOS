package com.autolos.contracts.events;

import java.time.Instant;

public record ContractGeneratedPayload(
        String contractId,
        String applicationId,
        String documentId,
        String storageKey,
        Instant generatedAt) {}