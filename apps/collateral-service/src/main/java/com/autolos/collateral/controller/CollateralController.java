package com.autolos.collateral.controller;

import com.autolos.collateral.service.ValuationEngine;
import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/collateral")
public class CollateralController {

    private final ValuationEngine valuationEngine;

    public CollateralController(ValuationEngine valuationEngine) {
        this.valuationEngine = valuationEngine;
    }

    @PostMapping("/valuate")
    public ResponseEntity<VehicleValuationResponse> valuate(@RequestBody VehicleValuationRequest request) {
        return ResponseEntity.ok(valuationEngine.evaluate(request));
    }
}