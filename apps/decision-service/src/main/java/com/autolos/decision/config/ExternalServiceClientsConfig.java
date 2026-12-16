package com.autolos.decision.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ExternalServiceClientsConfig {

    @Bean
    RestClient collateralClient(@Value("${services.collateral.url:http://localhost:18085}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }

    @Bean
    RestClient creditClient(@Value("${services.credit.url:http://localhost:18086}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }

    @Bean
    RestClient dealerClient(@Value("${services.dealer.url:http://localhost:18073}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }

    @Bean
    RestClient customerClient(@Value("${services.customer.url:http://localhost:18132}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }

    @Bean
    RestClient incomeClient(@Value("${services.income.url}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }

}
