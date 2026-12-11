package com.autolos.collateral.service.impl;

import com.autolos.collateral.service.ValuationEngine;
import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class BlackBookValuationEngineImpl implements ValuationEngine {

    private static final int MAX_ALLOWABLE_AGE_YEARS = 10;
    private static final int MAX_ALLOWABLE_MILEAGE = 120_000;
    private static final BigDecimal BASE_ANNUAL_DEPRECIATION = BigDecimal.valueOf(0.12);

    @Override
    public VehicleValuationResponse evaluate(VehicleValuationRequest request) {

        log.info("[VEHICLE_VALUATION_ENGINE] Starting black book engine for valuation of: {}, mileage={}, condition={}",
            request.model(), request.mileage(), request.condition());

        List<String> knockouts = new ArrayList<>();
        int currentYear = Year.now().getValue();
        int age = Math.max(0, currentYear - request.year());

        if(age > MAX_ALLOWABLE_AGE_YEARS) {
            knockouts.add("VEHICLE_TOO_OLD_FOR_TERM: Vehicle exceeds " + MAX_ALLOWABLE_AGE_YEARS + " years limit");
        }

        if (request.mileage() > MAX_ALLOWABLE_MILEAGE) {
            knockouts.add("EXCESSIVE_MILEAGE: Mileage " + request.mileage() + " exceeds " + MAX_ALLOWABLE_MILEAGE + " limit");
        }

        BigDecimal baseline = request.purchasePrice();
        BigDecimal ageFactor = BigDecimal.ONE.subtract(BASE_ANNUAL_DEPRECIATION.multiply(BigDecimal.valueOf(age)));
        if (ageFactor.compareTo(BigDecimal.valueOf(0.30)) < 0) {
            ageFactor = BigDecimal.valueOf(0.30); // Floor at 30% original value
        }

        BigDecimal mileagePenaltyRate = BigDecimal.valueOf(request.mileage())
            .divide(BigDecimal.valueOf(100_000), 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(0.05));

        BigDecimal netFactor = ageFactor.subtract(mileagePenaltyRate);
        if (netFactor.compareTo(BigDecimal.valueOf(0.25)) < 0) {
            netFactor = BigDecimal.valueOf(0.25);
        }

        BigDecimal wholesale = baseline.multiply(netFactor).setScale(2, RoundingMode.HALF_UP);
        BigDecimal retail = wholesale.multiply(BigDecimal.valueOf(1.18)).setScale(2, RoundingMode.HALF_UP);

        BigDecimal ltvLimit = BigDecimal.valueOf("NEW".equalsIgnoreCase(request.condition()) ? 125.0 : 115.0);
        boolean eligible = knockouts.isEmpty();

        log.info("[VEHICLE_VALUATION_ENGINE] Black book engine completed valuation. LTV={}, Retail={}",
            ltvLimit, retail);

        return new VehicleValuationResponse(
            request.vin(),
            wholesale,
            retail,
            ltvLimit,
            eligible,
            knockouts
        );

    }

}
