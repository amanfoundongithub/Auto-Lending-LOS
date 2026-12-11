package com.autolos.gateway.service;

import com.autolos.gateway.models.AuthenticatedUser;

import java.util.List;
import java.util.Optional;

public interface JwtService {
    Optional<AuthenticatedUser> validate(String token);
    List<String> getExcludedPaths();
}
