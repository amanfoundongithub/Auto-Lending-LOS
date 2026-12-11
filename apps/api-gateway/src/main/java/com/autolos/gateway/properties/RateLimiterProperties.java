package com.autolos.gateway.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimiterProperties {

    private Bucket bucket;
    private Caching cache;

    private boolean enabled;


    @Getter
    @Setter
    public static class Bucket {
        private int capacity;
        private int refillRequests;
        private int refillIntervalInMinutes;
    }

    @Getter
    @Setter
    public static class Caching {
        private double expiresAfterHours;
        private double maximumSize;
    }
}
