package com.autolos.dealer.service.impl;

import com.autolos.contracts.events.DealerAutoSuspendedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.TitleSlaBreachedPayload;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerRiskTelemetry;
import com.autolos.contracts.enums.DealerStatus;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerSlaBreachService;
import com.autolos.messaging.EventPublisher;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

@RequiredArgsConstructor
@Service
@Slf4j
public class DealerSlaBreachServiceImpl implements DealerSlaBreachService {

    @Getter
    @Value("${sla-breach.probation-threshold}")
    private int slaBreachProbationThreshold;

    @Getter
    @Value("${sla-breach.suspension-threshold}")
    private int slaBreachSuspensionThreshold;

    private final DealerRepository dealerRepository;
    private final EventPublisher   eventPublisher;

    @Override
    public void processSlaBreach(DomainEvent<TitleSlaBreachedPayload> event) {
        TitleSlaBreachedPayload payload = event.payload();
        DealerDocument dealer = findDealer(payload.dealerId());
        DealerRiskTelemetry telemetry = dealer.getRiskTelemetry();
        if (telemetry == null) telemetry = DealerRiskTelemetry.init();
        if (!telemetry.recordTitleSlaBreach(event.eventId(), payload.breachedAt())) {
            log.info("[DEALER RISK] Ignoring duplicate title breach eventId={}", event.eventId());
            return;
        }

        dealer.setRiskTelemetry(telemetry);
        boolean autoSuspended = telemetry.getOpenTitleDefectCount() >= this.getSlaBreachSuspensionThreshold()
            && dealer.getStatus() != DealerStatus.SUSPENDED
            && dealer.getStatus() != DealerStatus.TERMINATED;
        if (autoSuspended) {
            dealer.setStatus(DealerStatus.SUSPENDED);
        } else if (telemetry.getOpenTitleDefectCount() >= this.getSlaBreachProbationThreshold()
            && dealer.getStatus() == DealerStatus.ACTIVE) {
            dealer.setStatus(DealerStatus.PROBATION);
        }

        dealerRepository.save(dealer);
        if (autoSuspended) {
            eventPublisher.publish(DomainEvent.of(
                "dealer.auto.suspended",
                dealer.getId(),
                event.correlationId(),
                new DealerAutoSuspendedPayload(
                    dealer.getId(), "TITLE_SLA_THRESHOLD_EXCEEDED", Instant.now())
            ));
        }
    }

    private DealerDocument findDealer(String dealerId) {
        return dealerRepository.findById(dealerId)
            .orElseThrow(() -> new IllegalStateException("Dealer not found for risk event: " + dealerId));
    }

}
