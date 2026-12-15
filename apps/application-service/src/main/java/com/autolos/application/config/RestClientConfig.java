package com.autolos.application.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Value("${services.decision.url}")
    private String decisionServiceUrl;

    @Value("${services.docs.url}")
    private String docsServiceUrl;

    @Value("${services.customer.url}")
    private String customerServiceUrl;

    @Value("${services.dealer.url}")
    private String dealerServiceUrl;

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

    @Bean("customerClient")
    RestClient customerClient() {
        return RestClient.builder()
            .baseUrl(customerServiceUrl)
            .build();
    }

    @Bean("dealerClient")
    RestClient dealerClient() {
        return RestClient.builder()
            .baseUrl(dealerServiceUrl)
            .build();
    }

}
