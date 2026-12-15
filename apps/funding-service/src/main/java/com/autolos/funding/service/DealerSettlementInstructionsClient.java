package com.autolos.funding.service;

import com.autolos.contracts.dto.DealerSettlementInstructionsDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class DealerSettlementInstructionsClient {

    private final RestClient dealerClient;

    public DealerSettlementInstructionsClient(@Qualifier("dealerClient") RestClient dealerClient) {
        this.dealerClient = dealerClient;
    }

    public DealerSettlementInstructionsDto getInstructions(String dealerId) {
        DealerSettlementInstructionsDto instructions = dealerClient.get()
            .uri("/api/v1/dealers/{dealerId}/settlement-instructions", dealerId)
            .retrieve()
            .body(DealerSettlementInstructionsDto.class);
        if (instructions == null) {
            throw new IllegalStateException("Dealer service returned empty settlement instructions");
        }
        return instructions;
    }
}
