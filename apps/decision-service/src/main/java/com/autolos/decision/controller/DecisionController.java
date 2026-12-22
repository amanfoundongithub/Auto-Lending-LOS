package com.autolos.decision.controller;

import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.dto.CapacityRecalculationRequest;
import com.autolos.contracts.dto.CapacityRecalculationResponse;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.decision.service.UnderwritingEngine;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.math.BigDecimal;
import java.math.RoundingMode;

import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/decisions")
public class DecisionController {

    private final UnderwritingEngine engine;
    private final EventPublisher eventPublisher;

    public DecisionController(UnderwritingEngine engine, EventPublisher eventPublisher) {
        this.engine = engine;
        this.eventPublisher = eventPublisher;
    }

    @PostMapping("/evaluate")
    public ResponseEntity<DecisionRenderedPayload> evaluateApplication(
            @RequestBody ApplicationSubmittedPayload payload) {
        DecisionRenderedPayload decision = engine.evaluate(payload);

        // Publish DECISION_RENDERED event
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<DecisionRenderedPayload> event = DomainEvent.of(ApplicationEvents.DECISION_RENDERED_EVENT, decision.applicationId(),
                correlationId, decision);

        eventPublisher.publish(event);

        return ResponseEntity.ok(decision);
    }

    public record RateRefreshRequest(
            String applicationId,
            String dealerId,
            String creditTier,
            int tenorMonths,
            BigDecimal totalFinanced,
            BigDecimal dealerMarkupRate) {}

    public record RateRefreshResponse(
            BigDecimal buyRate,
            BigDecimal contractApr,
            DealerReserveDetails dealerReserve) {}

    @PostMapping("/rate-refresh")
    public ResponseEntity<RateRefreshResponse> refreshRate(@RequestBody RateRefreshRequest req) {
        CreditTier tier = CreditTier.valueOf(req.creditTier());
        DealerReserveDetails reserve = engine.calculateDealerReserve(
                req.applicationId() != null ? req.applicationId() : "RATE-REFRESH-" + req.dealerId(),
                req.dealerId(),
                tier,
                req.tenorMonths(),
                req.totalFinanced(),
                req.dealerMarkupRate(),
                BigDecimal.ZERO
        );

        return ResponseEntity.ok(new RateRefreshResponse(
                reserve.finalBuyRate(),
                reserve.contractApr(),
                reserve
        ));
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
