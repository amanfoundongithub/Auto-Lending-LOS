package com.autolos.application.listener;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.domain.StipulationStatus;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.IncomeVerifiedPayload;
import com.autolos.messaging.MessagingConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class IncomeVerifiedListener {

    private static final List<String> INCOME_STIP_CODES = List.of(
        "PROOF_OF_INCOME",
        "PAYSTUB_VERIFICATION",
        "TAX_RETURN_VERIFICATION",
        "PROOF_OF_INCOME_RECENT_PAYSTUB"
    );

    private final ApplicationRepository applicationRepository;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_INCOME_VERIFIED)
    public void onIncomeVerified(DomainEvent<?> event) {
        if (event == null || event.payload() == null) {
            return;
        }

        IncomeVerifiedPayload payload = objectMapper.convertValue(
            event.payload(),
            IncomeVerifiedPayload.class
        );

        applicationRepository.findById(payload.applicationId()).ifPresentOrElse(app -> {
            app.updateIncomeVerificationFromPayload(payload);

            boolean hasUndisclosedDebt = payload.undisclosedMonthlyDebtDetected() != null
                && payload.undisclosedMonthlyDebtDetected().compareTo(BigDecimal.ZERO) > 0;

            if ("CLEARED".equalsIgnoreCase(app.getIncomeVerificationResult().dispositionAction()) && !hasUndisclosedDebt) {
                clearIncomeStipulations(app);
            } else if (payload.toleranceExceeded() || hasUndisclosedDebt) {
                // Route back to manual underwriting review if already approved/countered
                ApplicationStatus status = app.isFraudHoldActive()
                    ? app.getStatusBeforeFraudHold() : app.getStatus();
                if (status == ApplicationStatus.DECIDED_APPROVED
                    || status == ApplicationStatus.DECIDED_COUNTER_OFFER) {
                    if (app.isFraudHoldActive()) {
                        app.setStatusBeforeFraudHold(ApplicationStatus.PENDING_MANUAL_REVIEW);
                    } else {
                        app.setStatus(ApplicationStatus.PENDING_MANUAL_REVIEW);
                    }
                }
            }

            applicationRepository.save(app);

            log.info("Synced verifiedMonthlyIncome={} onto applicationId={} (appStatus={}, disposition={})",
                payload.verifiedMonthlyIncome(),
                app.getId(),
                app.getStatus(),
                app.getIncomeVerificationResult().dispositionAction());
        }, () -> log.warn("Received IncomeVerifiedPayload for unknown applicationId={}", payload.applicationId()));
    }

    private void clearIncomeStipulations(ApplicationDocument app) {
        if (app.getStipulations() == null) {
            return;
        }
        for (StipulationItem stip : app.getStipulations()) {
            if (stip.getStipulationCode() != null
                && INCOME_STIP_CODES.contains(stip.getStipulationCode().toUpperCase())
                && stip.getStatus() != StipulationStatus.VERIFIED) {
                stip.setStatus(StipulationStatus.VERIFIED);
                stip.setUpdatedAt(Instant.now());
                stip.setVerifiedBy("income-service");
            }
        }
    }
}
