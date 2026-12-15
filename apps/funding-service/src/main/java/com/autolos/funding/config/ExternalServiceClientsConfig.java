package com.autolos.funding.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ExternalServiceClientsConfig {

    @Bean("dealerClient")
    RestClient dealerClient(@Value("${services.dealer.url:http://localhost:18073}") String dealerServiceUrl) {
        return RestClient.builder().baseUrl(dealerServiceUrl).build();
    }
}
