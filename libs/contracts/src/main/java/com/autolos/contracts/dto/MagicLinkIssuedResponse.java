package com.autolos.contracts.dto;

import java.time.Instant;

public record MagicLinkIssuedResponse(
    String magicLinkId,
    String applicationId,
    String signingUrl,
    Instant expiresAt
) {}
