package com.autolos.gateway.service.impl;

import com.autolos.gateway.properties.RateLimiterProperties;
import com.autolos.gateway.service.RateLimiterService;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimiterServiceImpl implements RateLimiterService {

    private final Cache<String, Bucket> buckets;
    private final RateLimiterProperties properties;

    public RateLimiterServiceImpl(RateLimiterProperties properties) {
        this.properties = properties;
        long expireMillis = (long) (properties.getCache().getExpiresAfterHours() * 3_600_000L);
        long maxSize = (long) properties.getCache().getMaximumSize();

        this.buckets = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMillis(expireMillis))
            .maximumSize(maxSize)
            .build();
    }

    @Override
    public ConsumptionProbe tryConsume(HttpServletRequest request) {
        String clientKey = getClientKey(request);
        Bucket bucket = buckets.get(clientKey, this::createNewBucket);
        return bucket.tryConsumeAndReturnRemaining(1);
    }

    private Bucket createNewBucket(String key) {
        Bandwidth limit = Bandwidth.builder()
            .capacity(properties.getBucket().getCapacity())
            .refillGreedy(properties.getBucket().getRefillRequests(), Duration.ofMinutes(properties.getBucket().getRefillIntervalInMinutes()))
            .build();
        return Bucket.builder()
            .addLimit(limit)
            .build();
    }

    private String getClientKey(HttpServletRequest request) {

        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isBlank()) {
            return "key:" + apiKey;
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return "ip:" + forwardedFor.split(",")[0].trim();
        }

        return "ip:" + request.getRemoteAddr();
    }

}
