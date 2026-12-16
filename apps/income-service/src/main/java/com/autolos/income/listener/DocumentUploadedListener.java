package com.autolos.income.listener;

import com.autolos.contracts.events.DocumentUploadedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.income.service.IncomeVerificationService;
import com.autolos.messaging.MessagingConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DocumentUploadedListener {

    private static final Set<String> INCOME_DOCUMENT_TYPES = Set.of(
        "PAYSTUB",
        "W2",
        "FORM_16",
        "TAX_RETURN",
        "ITR",
        "BANK_STATEMENT"
    );

    private final IncomeVerificationService incomeService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MessagingConstants.QUEUE_INCOME_DOC_UPLOADED)
    public void onDocumentUploaded(DomainEvent<?> event) {
        if (event == null || event.payload() == null) {
            log.warn("Received empty DocumentUploaded event in income-service");
            return;
        }

        DocumentUploadedPayload payload = objectMapper.convertValue(
            event.payload(),
            DocumentUploadedPayload.class
        );

        if (payload.documentType() == null
            || !INCOME_DOCUMENT_TYPES.contains(payload.documentType().toUpperCase())) {
            return; // Ignore non-income documents (e.g., DRIVER_LICENSE, INSURANCE_BINDER)
        }

        log.info("Processing income document upload eventId={} applicationId={} documentId={} type={}",
            event.eventId(), payload.applicationId(), payload.documentId(), payload.documentType());

        incomeService.handleIncomeDocumentUploaded(event.eventId(), payload);
    }
}
