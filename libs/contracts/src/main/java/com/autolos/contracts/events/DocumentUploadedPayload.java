package com.autolos.contracts.events;

import java.time.Instant;

public record DocumentUploadedPayload(
        String documentId,
        String applicationId,
        String documentType,
        String fileName,
        String storageKey,
        long fileSizeBytes,
        Instant uploadedAt) {}