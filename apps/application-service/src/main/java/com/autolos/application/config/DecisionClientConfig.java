package com.autolos.application.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class DecisionClientConfig {

    @Value("${services.decision.url:http://localhost:8554}")
    private String decisionServiceUrl;

    @Bean
    public RestClient decisionClient() {
        return RestClient.builder()
                .baseUrl(decisionServiceUrl)
                .build();
    }
}