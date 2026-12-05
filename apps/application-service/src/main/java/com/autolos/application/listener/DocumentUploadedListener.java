package com.autolos.application.listener;

import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.events.DocumentUploadedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.MessagingConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DocumentUploadedListener {

    private static final Logger log = LoggerFactory.getLogger(DocumentUploadedListener.class);

    private final LoanApplicationService applicationService;

    public DocumentUploadedListener(LoanApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_DOCUMENT_UPLOADED)
    public void onDocumentUploaded(DomainEvent<DocumentUploadedPayload> event) {
        DocumentUploadedPayload payload = event.payload();
        log.info("[RABBITMQ CONSUME] Received DocumentUploadedEvent: DocId='{}', AppId='{}', Type='{}'",
                payload.documentId(), payload.applicationId(), payload.documentType());

        applicationService.attachUploadedDocument(payload.applicationId(), payload.documentType(), payload.documentId());
    }
}