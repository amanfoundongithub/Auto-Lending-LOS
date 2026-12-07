package com.autolos.document.controller;

import com.autolos.contracts.dto.ContractGenerationResponse;
import com.autolos.contracts.dto.TilaContractRequest;
import com.autolos.document.service.TilaContractPdfRenderer;
import com.autolos.document.storage.StoragePort;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/documents/contracts")
public class ContractDocumentController {

    private static final Logger log = LoggerFactory.getLogger(ContractDocumentController.class);

    private final TilaContractPdfRenderer renderer;
    private final StoragePort storagePort;

    public ContractDocumentController(TilaContractPdfRenderer renderer, StoragePort storagePort) {
        this.renderer = renderer;
        this.storagePort = storagePort;
    }

    @PostMapping("/generate")
    public ResponseEntity<ContractGenerationResponse> generateContract(
            @RequestBody TilaContractRequest request) {

        byte[] pdfBytes = renderer.renderContractPdf(request);
        String docId = "DOC-CTR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String storageKey = request.applicationId() + "/" + docId + ".pdf";

        try (ByteArrayInputStream in = new ByteArrayInputStream(pdfBytes)) {
            storagePort.store(storageKey, in, pdfBytes.length, MediaType.APPLICATION_PDF_VALUE);
            log.info("[CONTRACT GENERATED] DocId='{}', AppId='{}', Size='{} bytes'", docId, request.applicationId(), pdfBytes.length);
        } catch (Exception e) {
            log.error("[STORAGE ERROR] Failed to store contract PDF for AppId='{}'", request.applicationId(), e);
            throw new RuntimeException("Storage failure during PDF write", e);
        }

        return ResponseEntity.ok(new ContractGenerationResponse(
                docId,
                request.applicationId(),
                storageKey,
                "Contract-" + request.applicationId() + ".pdf",
                pdfBytes.length,
                Instant.now()
        ));
    }

    @GetMapping("/{applicationId}/{documentId}/download")
    public ResponseEntity<ByteArrayResource> downloadContract(
            @PathVariable String applicationId,
            @PathVariable String documentId) {

        String storageKey = applicationId + "/" + documentId + ".pdf";
        try {
            byte[] fileBytes = storagePort.retrieve(storageKey);
            if (fileBytes == null || fileBytes.length == 0) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"Contract-" + applicationId + ".pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(fileBytes.length)
                    .body(new ByteArrayResource(fileBytes));
        } catch (Exception e) {
            log.error("[STORAGE ERROR] Failed to retrieve contract for key: {}", storageKey, e);
            return ResponseEntity.notFound().build();
        }
    }
}