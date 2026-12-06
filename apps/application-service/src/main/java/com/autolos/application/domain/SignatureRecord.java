package com.autolos.application.domain;

import java.time.Instant;

public record SignatureRecord(
        String role,
        String signedBy,
        String ipAddress,
        String signatureMethod,
        Instant signedAt
) {}
