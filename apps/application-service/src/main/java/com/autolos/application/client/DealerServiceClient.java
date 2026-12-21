package com.autolos.application.client;

import com.autolos.contracts.dto.DealerOriginationProfileDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
@Slf4j
public class DealerServiceClient {

    private final RestClient dealerClient;

    public DealerServiceClient(
        @Qualifier("dealerClient") RestClient dealerClient
    ) {
        this.dealerClient = dealerClient;
    }

    public DealerOriginationProfileDto getProfile(String dealerId, String rooftopId) {
        try {
            log.info("[DEALER SERVICE CLIENT] Fetching dealer profile for dealerId={}, rooftopId={}",
                dealerId, rooftopId);
            return dealerClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/api/v1/dealers/profile")
                    .queryParam("dealerId", dealerId)
                    .queryParam("rooftopId", rooftopId)
                    .build())
                .retrieve()
                .body(DealerOriginationProfileDto.class);
        } catch (ResponseStatusException ex) {
            log.error("[DEALER SERVICE CLIENT] Error while fetching dealer profile", ex);
            return null;
        }
    }

}
