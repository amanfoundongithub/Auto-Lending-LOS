package com.autolos.collateral.controller;

import com.autolos.collateral.service.ValuationEngine;
import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/collateral")
public class CollateralController {

    private final ValuationEngine valuationEngine;

    @PostMapping("/valuate")
    public ResponseEntity<VehicleValuationResponse> valuate(
        @Valid @RequestBody VehicleValuationRequest request
    ) {
        return ResponseEntity.ok(valuationEngine.evaluate(request));
    }

}
