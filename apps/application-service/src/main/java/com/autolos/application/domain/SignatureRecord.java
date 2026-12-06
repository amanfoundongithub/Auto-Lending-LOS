package com.autolos.application.domain;

import java.time.Instant;

public record SignatureRecord(
        String signedBy,
        String ipAddress,
        String signatureMethod,
        Instant signedAt
) {}
