package com.autolos.gateway.service;

import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;

public interface RateLimiterService {
    ConsumptionProbe tryConsume(HttpServletRequest request);
}
