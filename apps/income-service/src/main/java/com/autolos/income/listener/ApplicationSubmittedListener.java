package com.autolos.income.listener;

import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.income.service.IncomeVerificationService;
import com.autolos.messaging.MessagingConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApplicationSubmittedListener {

    private final IncomeVerificationService incomeService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MessagingConstants.QUEUE_INCOME_APP_SUBMITTED)
    public void onApplicationSubmitted(DomainEvent<?> event) {
        if (event == null || event.payload() == null) {
            log.warn("Received empty ApplicationSubmitted event in income-service");
            return;
        }

        ApplicationSubmittedPayload payload = objectMapper.convertValue(
            event.payload(),
            ApplicationSubmittedPayload.class
        );

        log.info("Received application.submitted eventId={} for applicationId={} — initializing baseline income assessment",
            event.eventId(), payload.applicationId());

        incomeService.initializeFromSubmission(payload, event.eventId());
    }
}
