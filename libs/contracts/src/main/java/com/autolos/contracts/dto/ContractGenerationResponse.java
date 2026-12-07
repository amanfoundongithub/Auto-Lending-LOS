package com.autolos.contracts.dto;

import java.time.Instant;

public record ContractGenerationResponse(
        String documentId,
        String applicationId,
        String storageKey,
        String fileName,
        long fileSizeBytes,
        Instant generatedAt) {}