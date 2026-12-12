package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationDocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationDocumentServiceImpl implements ApplicationDocumentService {

    private final LoanApplicationRepository repository;

    @Override
    public void attachUploadedDocument(String applicationId, String documentType, String documentId) {
        LoanApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        boolean matched = false;
        if (doc.getStipulations() != null) {
            for (StipulationItem item : doc.getStipulations()) {
                if (item.getStipulationCode().equalsIgnoreCase(documentType)) {
                    item.attachDocument(documentId);
                    matched = true;
                    log.info("[STIP_ATTACHED] AppId='{}', Stip='{}', DocId='{}'", applicationId, documentType,
                        documentId);
                    break;
                }
            }
        }

        if (!matched) {
            log.warn("[STIP_UNMATCHED] Received DocId='{}' for AppId='{}' with Type='{}' but no matching stip found",
                documentId, applicationId, documentType);
        }

        doc.setUpdatedAt(Instant.now());
        repository.save(doc);
    }

}
