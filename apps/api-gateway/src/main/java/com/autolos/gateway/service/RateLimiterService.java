package com.autolos.gateway.service;

import jakarta.servlet.http.HttpServletRequest;

public interface RateLimiterService {
    boolean tryConsume(HttpServletRequest request);
}
