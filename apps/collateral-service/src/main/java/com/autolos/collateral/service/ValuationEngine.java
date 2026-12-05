package com.autolos.collateral.service;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ValuationEngine {

    private static final int MAX_ALLOWABLE_AGE_YEARS = 10;
    private static final int MAX_ALLOWABLE_MILEAGE = 120_000;
    private static final BigDecimal BASE_ANNUAL_DEPRECIATION = BigDecimal.valueOf(0.12);

    public VehicleValuationResponse evaluate(VehicleValuationRequest req) {
        List<String> knockouts = new ArrayList<>();
        int currentYear = Year.now().getValue();
        int age = Math.max(0, currentYear - req.year());

        if (age > MAX_ALLOWABLE_AGE_YEARS) {
            knockouts.add("VEHICLE_TOO_OLD_FOR_TERM: Vehicle exceeds " + MAX_ALLOWABLE_AGE_YEARS + " years limit");
        }

        if (req.mileage() > MAX_ALLOWABLE_MILEAGE) {
            knockouts.add("EXCESSIVE_MILEAGE: Mileage " + req.mileage() + " exceeds " + MAX_ALLOWABLE_MILEAGE + " limit");
        }

        // Simulate Black Book algorithm: baseline invoice depreciated by age and mileage
        BigDecimal baseline = req.purchasePrice();
        BigDecimal ageFactor = BigDecimal.ONE.subtract(BASE_ANNUAL_DEPRECIATION.multiply(BigDecimal.valueOf(age)));
        if (ageFactor.compareTo(BigDecimal.valueOf(0.30)) < 0) {
            ageFactor = BigDecimal.valueOf(0.30); // Floor at 30% original value
        }

        BigDecimal mileagePenaltyRate = BigDecimal.valueOf(req.mileage())
                .divide(BigDecimal.valueOf(100_000), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(0.05));

        BigDecimal netFactor = ageFactor.subtract(mileagePenaltyRate);
        if (netFactor.compareTo(BigDecimal.valueOf(0.25)) < 0) {
            netFactor = BigDecimal.valueOf(0.25);
        }

        BigDecimal wholesale = baseline.multiply(netFactor).setScale(2, RoundingMode.HALF_UP);
        BigDecimal retail = wholesale.multiply(BigDecimal.valueOf(1.18)).setScale(2, RoundingMode.HALF_UP);

        BigDecimal ltvLimit = "NEW".equalsIgnoreCase(req.condition()) ? BigDecimal.valueOf(125.0) : BigDecimal.valueOf(115.0);
        boolean eligible = knockouts.isEmpty();

        return new VehicleValuationResponse(
                req.vin(),
                wholesale,
                retail,
                ltvLimit,
                eligible,
                knockouts
        );
    }
}