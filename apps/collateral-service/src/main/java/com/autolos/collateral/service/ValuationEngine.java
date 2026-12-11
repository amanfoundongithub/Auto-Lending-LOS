package com.autolos.collateral.service;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;

public interface ValuationEngine {
    VehicleValuationResponse evaluate(VehicleValuationRequest request);
}
