package com.autolos.document.controller;

import com.autolos.document.models.UploadDocumentRequest;
import com.autolos.document.models.UploadDocumentResponse;
import com.autolos.document.service.DocumentUploadService;
import com.autolos.document.storage.StorageService;
import com.autolos.document.repository.DocumentRepository;
import com.autolos.document.storage.StoragePort;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final StorageService storageService;
    private final DocumentUploadService uploadService;
    private final DocumentRepository documentRepository;
    private final StoragePort storagePort;

    @GetMapping("/{documentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable String documentId) {
        var document = documentRepository.findByDocumentId(documentId)
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                HttpStatus.NOT_FOUND, "Document not found: " + documentId));
        if (document.getStorageLocation() == null) {
            throw new IllegalStateException("Document has no storage location: " + documentId);
        }
        byte[] content = storagePort.retrieve(document.getStorageLocation());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(document.getContentType()))
            .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                org.springframework.http.ContentDisposition.attachment().filename(document.getFileName()).build().toString())
            .contentLength(content.length)
            .body(content);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadDocumentResponse> uploadDocument(
        @RequestParam("file") MultipartFile file,
        @RequestBody UploadDocumentRequest request
    ) {

        UploadDocumentResponse uploadResponse = uploadService.upload(request, file);
        if(!Objects.equals(uploadResponse.status(), "UPLOADED")) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(uploadResponse);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(uploadResponse);
    }

    @PostMapping("/fetch")
    public ResponseEntity<byte[]> get(
        @RequestParam String storageKey
    ) {
        return ResponseEntity.status(HttpStatus.OK)
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(storageService.retrieve(storageKey));
    }

}
