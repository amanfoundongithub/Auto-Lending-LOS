package com.autolos.document.service;

import com.autolos.contracts.events.AdverseActionGeneratedPayload;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.document.domain.DocumentMetadata;
import com.autolos.document.repository.DocumentRepository;
import com.autolos.document.storage.StoragePort;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class AdverseActionNoticeService {

    private static final Logger log = LoggerFactory.getLogger(AdverseActionNoticeService.class);

    private final DocumentRepository documentRepository;
    private final EventPublisher eventPublisher;
    private final StoragePort storagePort;
    private final AdverseActionNoticePdfRenderer pdfRenderer;

    public AdverseActionNoticeService(DocumentRepository documentRepository, EventPublisher eventPublisher,
                                     StoragePort storagePort, AdverseActionNoticePdfRenderer pdfRenderer) {
        this.documentRepository = documentRepository;
        this.eventPublisher = eventPublisher;
        this.storagePort = storagePort;
        this.pdfRenderer = pdfRenderer;
    }

    public void generateNotice(String eventId, ApplicationDeclinedPayload payload) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Application decline event ID is required");
        }
        String noticeId = "AAN-" + UUID.nameUUIDFromBytes(eventId.getBytes(StandardCharsets.UTF_8));
        var existing = documentRepository.findById(noticeId);
        if (existing.isPresent()) {
            publishGenerated(payload.applicationId(), noticeId, existing.get().getCreatedAt());
            return;
        }
        log.info("[AAN GENERATION START] AppId='{}', NoticeId='{}'", payload.applicationId(), noticeId);

        Instant generatedAt = Instant.now();
        byte[] content = pdfRenderer.render(noticeId, generatedAt, payload);
        String storageKey = payload.applicationId() + "/" + noticeId + ".pdf";
        storagePort.store(storageKey, new ByteArrayInputStream(content), content.length, "application/pdf");
        DocumentMetadata metadata = new DocumentMetadata();
        metadata.setId(noticeId);
        metadata.setDocumentId(noticeId);
        metadata.setApplicationId(payload.applicationId());
        metadata.setDocumentType("ADVERSE_ACTION_NOTICE");
        metadata.setFileName("Adverse_Action_Notice_" + payload.applicationId() + ".pdf");
        metadata.setContentType("application/pdf");
        metadata.setFileSizeBytes((long) content.length);
        metadata.setStorageLocation(storageKey);
        metadata.setCreatedAt(generatedAt);

        documentRepository.save(metadata);

        publishGenerated(payload.applicationId(), noticeId, metadata.getCreatedAt());
        log.info("[AAN GENERATED & STORED] NoticeId='{}', AppId='{}'", noticeId, payload.applicationId());
    }

    private void publishGenerated(String applicationId, String noticeId, Instant generatedAt) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        AdverseActionGeneratedPayload eventPayload = new AdverseActionGeneratedPayload(
                applicationId,
                noticeId,
                "/api/v1/documents/" + noticeId + "/download",
                generatedAt
        );

        DomainEvent<AdverseActionGeneratedPayload> event = DomainEvent.of(
                "ADVERSE_ACTION_GENERATED",
                applicationId,
                correlationId,
                eventPayload
        );
        eventPublisher.publish(event);
    }
}
