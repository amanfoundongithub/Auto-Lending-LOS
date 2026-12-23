package com.autolos.decision.controller;

import com.autolos.contracts.dto.*;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.math.BigDecimal;
import java.math.RoundingMode;

import com.autolos.decision.rateRefresh.RateRefreshService;
import com.autolos.decision.underwriting.UnderwritingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/decisions")
public class DecisionController {

    private final UnderwritingService underwritingService;
    private final RateRefreshService  rateRefreshService;

    @PostMapping("/evaluate")
    public ResponseEntity<DecisionRenderedPayload> evaluateApplication(
        @RequestBody ApplicationSubmittedPayload payload
    ) {
        return ResponseEntity.ok(
            underwritingService.evaluate(payload)
        );
    }

    @PostMapping("/rate-refresh")
    public ResponseEntity<RateRefreshResponse> refreshRate(
        @RequestBody RateRefreshRequest req
    ) {
        return ResponseEntity.ok(
            rateRefreshService.refreshRate(req)
        );
    }

    @PostMapping("/recalculate-capacity")
    public ResponseEntity<CapacityRecalculationResponse> recalculateCapacity(@RequestBody CapacityRecalculationRequest req) {

        BigDecimal housing = req.householdHousingExpense() != null ? req.householdHousingExpense() : BigDecimal.ZERO;
        BigDecimal priDebt = req.primaryBureauDebt() != null ? req.primaryBureauDebt() : BigDecimal.ZERO;
        BigDecimal coDebt = req.coBureauDebt() != null ? req.coBureauDebt() : BigDecimal.ZERO;
        BigDecimal payment = req.contractMonthlyPayment() != null ? req.contractMonthlyPayment() : BigDecimal.ZERO;

        BigDecimal totalDebt = housing.add(priDebt).add(coDebt).add(payment);
        BigDecimal grossIncome = req.revisedGrossHouseholdIncome();

        if (grossIncome == null || grossIncome.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.ok(new CapacityRecalculationResponse(
                    BigDecimal.ZERO,
                    BigDecimal.valueOf(100.00),
                    BigDecimal.valueOf(100.00),
                    true,
                    true
            ));
        }

        BigDecimal dti = totalDebt
                .divide(grossIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pti = payment
                .divide(grossIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        boolean hardDtiExceeded = dti.compareTo(BigDecimal.valueOf(50.00)) > 0;
        boolean borderlineDtiExceeded = dti.compareTo(BigDecimal.valueOf(45.00)) > 0;

        return ResponseEntity.ok(new CapacityRecalculationResponse(
                grossIncome,
                dti,
                pti,
                hardDtiExceeded,
                borderlineDtiExceeded
        ));
    }

}
