package com.autolos.dealer.listener;

import com.autolos.contracts.events.DealerAutoSuspendedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.RecourseClawbackPayload;
import com.autolos.contracts.events.TitleSlaBreachedPayload;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerRiskTelemetry;
import com.autolos.dealer.domain.DealerStatus;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DealerRiskEventListener {

    private static final int PROBATION_TITLE_DEFECT_THRESHOLD = 3;
    private static final int SUSPENSION_TITLE_DEFECT_THRESHOLD = 5;

    private final DealerRepository dealerRepository;
    private final EventPublisher eventPublisher;

    @RabbitListener(queues = MessagingConstants.QUEUE_DEALER_TITLE_SLA_BREACHED)
    public void onTitleSlaBreached(DomainEvent<TitleSlaBreachedPayload> event) {
        TitleSlaBreachedPayload payload = event.payload();
        DealerDocument dealer = findDealer(payload.dealerId());
        DealerRiskTelemetry telemetry = dealer.getRiskTelemetry();
        if (telemetry == null) telemetry = DealerRiskTelemetry.init();
        if (!telemetry.recordTitleSlaBreach(event.eventId(), payload.breachedAt())) {
            log.info("[DEALER RISK] Ignoring duplicate title breach eventId={}", event.eventId());
            return;
        }

        dealer.setRiskTelemetry(telemetry);
        boolean autoSuspended = telemetry.getOpenTitleDefectCount() >= SUSPENSION_TITLE_DEFECT_THRESHOLD
            && dealer.getStatus() != DealerStatus.SUSPENDED
            && dealer.getStatus() != DealerStatus.TERMINATED;
        if (autoSuspended) {
            dealer.setStatus(DealerStatus.SUSPENDED);
        } else if (telemetry.getOpenTitleDefectCount() >= PROBATION_TITLE_DEFECT_THRESHOLD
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

    @RabbitListener(queues = MessagingConstants.QUEUE_DEALER_RECOURSE_CLAWBACK_TRIGGERED)
    public void onRecourseClawbackTriggered(DomainEvent<RecourseClawbackPayload> event) {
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
