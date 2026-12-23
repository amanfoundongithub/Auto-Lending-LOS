package com.autolos.decision.client.impl;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.decision.client.CollateralServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
@Slf4j
public class CollateralServiceClientImpl implements CollateralServiceClient {

    private final RestClient collateralClient;

    public CollateralServiceClientImpl(
        @Qualifier("collateralClient") RestClient collateralClient
    ) {
        this.collateralClient = collateralClient;
    }


    @Override
    public Optional<VehicleValuationResponse> getValuation(VehicleValuationRequest request) {
        try {
            VehicleValuationResponse valuation = collateralClient.post()
                .uri("/api/v1/collateral/valuate")
                .body(request)
                .retrieve()
                .body(VehicleValuationResponse.class);
            return Optional.ofNullable(valuation);
        } catch (Exception ex) {
            log.warn("[VALUATION SERVICE] Error while fetching valuation for collateral", ex);
            return Optional.empty();
        }
    }

}
