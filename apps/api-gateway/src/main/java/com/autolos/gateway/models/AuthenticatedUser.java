package com.autolos.gateway.models;

import io.jsonwebtoken.Claims;

public record AuthenticatedUser(
    String userId,
    String roles,
    Claims claims
) {}
