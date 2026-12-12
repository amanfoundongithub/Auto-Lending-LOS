package com.autolos.document.service.impl;

import com.autolos.contracts.events.DocumentUploadedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.domain.DocumentMetadata;
import com.autolos.document.models.UploadDocumentRequest;
import com.autolos.document.models.UploadDocumentResponse;
import com.autolos.document.repository.DocumentRepository;
import com.autolos.document.service.DocumentUploadService;
import com.autolos.document.storage.StorageService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentUploadServiceImpl implements DocumentUploadService {

    private final StorageService storageService;
    private final DocumentRepository repository;
    private final EventPublisher eventPublisher;

    @Override
    public UploadDocumentResponse upload(UploadDocumentRequest request, MultipartFile file) {

        log.info("Received request to bind the document: {} to applicationId: {} for: {}",
            request.fileName(), request.applicationId(), request.documentType());

        String docId = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        try {
            String storageKey = storageService.store(file.getInputStream(), file.getSize(), file.getContentType(), request.applicationId(),
                request.fileName());
            DocumentMetadata newDocument = new DocumentMetadata(
                docId,
                request.applicationId(),
                request.documentType(),
                request.fileName(),
                file.getContentType(),
                file.getSize(),
                storageKey,
                request.uploadedBy()
            );

            repository.save(newDocument);
            log.info("Saved document with Id: {} for applicationId: {}",
                docId, request.applicationId());

            DocumentUploadedPayload payload = new DocumentUploadedPayload(
                docId,
                request.applicationId(),
                request.documentType(),
                request.fileName(),
                storageKey,
                file.getSize(),
                Instant.now()
            );

            String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
            DomainEvent<DocumentUploadedPayload> event = DomainEvent.of(
                "DOCUMENT_UPLOADED",
                request.applicationId(),
                correlationId,
                payload
            );

            eventPublisher.publish(event);

            return new UploadDocumentResponse(
                request.applicationId(),
                docId,
                storageKey,
                request.documentType(),
                "UPLOADED"
            );

        } catch (IOException e) {
            log.error("Error while uploading document to the storage", e);
            return new UploadDocumentResponse(
                request.applicationId(),
                docId,
                "",
                request.documentType(),
                "FAILED"
            );
        }

    }

}
