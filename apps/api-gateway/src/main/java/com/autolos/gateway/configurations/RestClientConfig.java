package com.autolos.gateway.configurations;

import com.autolos.gateway.properties.HttpClientProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    private final HttpClientProperties properties;

    public RestClientConfig(HttpClientProperties properties) {
        this.properties = properties;
    }

    @Bean
    RestClient gatewayRestClient() {

        PoolingHttpClientConnectionManager connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
            .setMaxConnTotal(properties.getConnection().getMaxConnectionsTotal())
            .setMaxConnPerRoute(properties.getConnection().getMaxConnectionsPerRoute())
            .setDefaultConnectionConfig(ConnectionConfig.custom()
                .setConnectTimeout(Timeout.ofSeconds(properties.getConnection().getConnectionTimeoutInSeconds()))
                .build())
            .build();

        RequestConfig requestConfig = RequestConfig.custom()
            .setResponseTimeout(Timeout.ofSeconds(properties.getRequest().getResponseTimeoutInSeconds()))
            .setConnectionRequestTimeout(Timeout.ofSeconds(properties.getRequest().getConnectionRequestTimeoutInSeconds()))
            .build();

        CloseableHttpClient httpClient = HttpClients.custom()
            .setConnectionManager(connectionManager)
            .setDefaultRequestConfig(requestConfig)
            .disableAutomaticRetries()
            .build();

        return RestClient.builder()
            .requestFactory(new HttpComponentsClientHttpRequestFactory(httpClient))
            .build();

    }

    @Bean
    CircuitBreakerRegistry circuitBreakerRegistry() {

        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
            .slidingWindowSize(properties.getResilience().getSlidingWindowSize())
            .minimumNumberOfCalls(properties.getResilience().getMinNumberOfCalls())
            .failureRateThreshold((float) properties.getResilience().getFailureRateThreshold())
            .slowCallDurationThreshold(Duration.ofSeconds(properties.getResilience().getSlowCallDurationThresholdInSeconds()))
            .slowCallRateThreshold((float) properties.getResilience().getSlowCallRateThreshold())
            .waitDurationInOpenState(Duration.ofSeconds(properties.getResilience().getWaitDurationInOpenStateInSeconds()))
            .permittedNumberOfCallsInHalfOpenState(properties.getResilience().getPermittedNumberOfCallsInHalfOpenState())
            .build();

        return CircuitBreakerRegistry.of(config);
    }


}
