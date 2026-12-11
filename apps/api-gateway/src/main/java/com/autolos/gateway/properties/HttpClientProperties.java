package com.autolos.gateway.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "http-client")
public class HttpClientProperties {

    private ConnectionProperties connection;
    private SocketProperties request;
    private ResilienceProperties resilience;

    @Getter
    @Setter
    public static class ConnectionProperties {
        private int maxConnectionsTotal;
        private int maxConnectionsPerRoute;
        private int connectionTimeoutInSeconds;
    }

    @Getter
    @Setter
    public static class SocketProperties {
        private int responseTimeoutInSeconds;
        private int connectionRequestTimeoutInSeconds;
    }

    @Getter
    @Setter
    public static class ResilienceProperties {
        private int slidingWindowSize;
        private int minNumberOfCalls;
        private double failureRateThreshold;
        private int slowCallDurationThresholdInSeconds;
        private double slowCallRateThreshold;
        private int waitDurationInOpenStateInSeconds;
        private int permittedNumberOfCallsInHalfOpenState;
    }

}
