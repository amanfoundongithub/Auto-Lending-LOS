package com.autolos.decision.client;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;

import java.util.Optional;

public interface CollateralServiceClient {
    Optional<VehicleValuationResponse> getValuation(VehicleValuationRequest request);
}
