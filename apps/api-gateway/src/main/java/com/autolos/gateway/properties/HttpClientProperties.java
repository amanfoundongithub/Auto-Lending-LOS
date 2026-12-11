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

}
