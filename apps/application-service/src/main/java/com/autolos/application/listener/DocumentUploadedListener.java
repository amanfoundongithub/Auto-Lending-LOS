package com.autolos.application.listener;

import com.autolos.application.service.ApplicationDocumentService;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.events.DocumentUploadedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.MessagingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class DocumentUploadedListener {

    private final ApplicationDocumentService documentService;

    @RabbitListener(queues = MessagingConstants.QUEUE_APPLICATION_DOCUMENT_UPLOADED)
    public void onDocumentUploaded(DomainEvent<DocumentUploadedPayload> event) {
        DocumentUploadedPayload payload = event.payload();
        log.info("[RABBITMQ CONSUME] Received DocumentUploadedEvent: DocId='{}', AppId='{}', Type='{}'",
                payload.documentId(), payload.applicationId(), payload.documentType());

        documentService.attachUploadedDocument(payload.applicationId(), payload.documentType(), payload.documentId());
    }

}
