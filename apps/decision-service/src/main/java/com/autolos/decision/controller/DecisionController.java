package com.autolos.decision.controller;

import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.decision.service.UnderwritingEngine;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.math.BigDecimal;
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
        DomainEvent<DecisionRenderedPayload> event = DomainEvent.of("DECISION_RENDERED", decision.applicationId(),
                correlationId, decision);

        eventPublisher.publish(event);

        return ResponseEntity.ok(decision);
    }

    public record RateRefreshRequest(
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
                tier,
                req.tenorMonths(),
                req.totalFinanced(),
                req.dealerMarkupRate(),
                BigDecimal.ZERO
        );

        return ResponseEntity.ok(new RateRefreshResponse(
                reserve.buyRate(),
                reserve.contractApr(),
                reserve
        ));
    }
}