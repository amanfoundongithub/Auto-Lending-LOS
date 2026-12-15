package com.autolos.application.service;

import com.autolos.contracts.dto.DealerOriginationProfileDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class DealerOriginationProfileClient {

    private final RestClient dealerClient;

    public DealerOriginationProfileClient(@Qualifier("dealerClient") RestClient dealerClient) {
        this.dealerClient = dealerClient;
    }

    public DealerOriginationProfileDto getProfile(String dealerId, String rooftopId) {
        return dealerClient.get()
            .uri(uriBuilder -> uriBuilder
                .path("/api/v1/dealers/profile")
                .queryParam("dealerId", dealerId)
                .queryParam("rooftopId", rooftopId)
                .build())
            .retrieve()
            .body(DealerOriginationProfileDto.class);
    }
}
