package com.autolos.decision.client.impl;

import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.decision.client.CustomerServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
@Slf4j
public class CustomerServiceClientImpl implements CustomerServiceClient {

    private final RestClient customerClient;

    public CustomerServiceClientImpl(
        @Qualifier("customerClient") RestClient customerClient
    ) {
        this.customerClient = customerClient;
    }

    @Override
    public Optional<CustomerExposureResponse> getExposure(String customerId) {
        try {
            CustomerExposureResponse creditResponse = customerClient.get()
                .uri("/api/v1/customers/{customerId}/exposure", customerId)
                .retrieve()
                .body(CustomerExposureResponse.class);
            return Optional.ofNullable(creditResponse);
        } catch (Exception ex) {
            log.warn("[CREDIT SERVICE] Error while pulling credit reports", ex);
            return Optional.empty();
        }
    }

}
