package com.autolos.document.controller;

import com.autolos.contracts.events.DocumentUploadedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.storage.StoragePort;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    private final StoragePort storagePort;
    private final EventPublisher eventPublisher;

    public DocumentController(StoragePort storagePort, EventPublisher eventPublisher) {
        this.storagePort = storagePort;
        this.eventPublisher = eventPublisher;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("applicationId") String applicationId,
            @RequestParam("documentType") String documentType) throws IOException {

        String docId = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String storageKey = applicationId + "/" + docId + "_" + file.getOriginalFilename();

        storagePort.store(storageKey, file.getInputStream(), file.getSize(), file.getContentType());
        log.info("[DOCUMENT STORED] Id='{}', AppId='{}', Type='{}'", docId, applicationId, documentType);

        DocumentUploadedPayload payload = new DocumentUploadedPayload(
                docId,
                applicationId,
                documentType,
                file.getOriginalFilename(),
                storageKey,
                file.getSize(),
                Instant.now()
        );

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<DocumentUploadedPayload> event = DomainEvent.of(
                "DOCUMENT_UPLOADED",
                applicationId,
                correlationId,
                payload
        );

        eventPublisher.publish(event);

        return ResponseEntity.ok(Map.of(
                "documentId", docId,
                "applicationId", applicationId,
                "documentType", documentType,
                "storageKey", storageKey,
                "status", "UPLOADED"
        ));
    }

    @GetMapping("/{storageKeyPrefix}/{fileName}")
    public ResponseEntity<byte[]> getDocument(
            @PathVariable String storageKeyPrefix,
            @PathVariable String fileName) {
        String key = storageKeyPrefix + "/" + fileName;
        byte[] data = storagePort.retrieve(key);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(data);
    }
}