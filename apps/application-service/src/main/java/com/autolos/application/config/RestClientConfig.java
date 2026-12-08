package com.autolos.application.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Rest client configuration for connecting to decisioning and docs services for
 * Auto-LOS application.
 * 
 * @author amanfoundongithub
 * 
 */
@Configuration
public class RestClientConfig {

    @Value("${services.decision.url:http://localhost:8553}")
    private String decisionServiceUrl;

    @Value("${services.docs.url:http://localhost:8087}")
    private String docsServiceUrl;

    @Bean("decisionClient")
    RestClient decisionClient() {
        return RestClient.builder()
                .baseUrl(decisionServiceUrl)
                .build();
    }

    @Bean("docsClient")
    RestClient docsClient() {
        return RestClient.builder()
                .baseUrl(docsServiceUrl)
                .build();
    }
}