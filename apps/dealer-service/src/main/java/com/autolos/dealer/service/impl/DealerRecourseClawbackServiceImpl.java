package com.autolos.dealer.service.impl;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.RecourseClawbackPayload;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerRiskTelemetry;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerRecourseClawbackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class DealerRecourseClawbackServiceImpl implements DealerRecourseClawbackService {

    private final DealerRepository dealerRepository;

    @Override
    public void performRecourse(DomainEvent<RecourseClawbackPayload> event) {
        RecourseClawbackPayload payload = event.payload();
        if (payload.clawbackAmount() == null || payload.clawbackAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        DealerDocument dealer = findDealer(payload.dealerId());
        DealerRiskTelemetry telemetry = dealer.getRiskTelemetry();
        if (telemetry == null) telemetry = DealerRiskTelemetry.init();
        if (!telemetry.recordClawback(event.eventId(), payload.clawbackAmount())) {
            log.info("[DEALER RISK] Ignoring duplicate clawback eventId={}", event.eventId());
            return;
        }
        dealer.setRiskTelemetry(telemetry);
        dealerRepository.save(dealer);
    }

    private DealerDocument findDealer(String dealerId) {
        return dealerRepository.findById(dealerId)
            .orElseThrow(() -> new IllegalStateException("Dealer not found for risk event: " + dealerId));
    }

}
