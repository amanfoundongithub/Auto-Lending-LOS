package com.autolos.contracts.dto;

public record TokenResponse(
    String accessToken,
    String refreshToken,
    String tokenType,
    long expiresInSeconds,
    UserPrincipalSummary user
) {}
