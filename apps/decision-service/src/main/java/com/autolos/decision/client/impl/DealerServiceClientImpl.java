package com.autolos.decision.client.impl;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.decision.client.DealerServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
@Slf4j
public class DealerServiceClientImpl implements DealerServiceClient {

    private final RestClient dealerClient;

    public DealerServiceClientImpl(
        @Qualifier("dealerClient") RestClient dealerClient
    ) {
        this.dealerClient = dealerClient;
    }

    @Override
    public Optional<DealerReserveDetails> getDealerReserve(String dealerId, DealerReserveCalculationRequest request) {
        try {
            DealerReserveDetails reserveDetails =  dealerClient.post()
                .uri("/api/v1/dealers/{dealerId}/reserve", dealerId)
                .body(request)
                .retrieve()
                .body(DealerReserveDetails.class);
            return Optional.ofNullable(reserveDetails);
        } catch (Exception ex) {
            log.warn("[DEALER SERVICE] Unable to reach the dealer reserve", ex);
            return Optional.empty();
        }
    }

}
