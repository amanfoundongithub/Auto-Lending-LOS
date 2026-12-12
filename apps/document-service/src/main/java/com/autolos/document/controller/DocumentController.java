package com.autolos.document.controller;

import com.autolos.document.models.UploadDocumentRequest;
import com.autolos.document.models.UploadDocumentResponse;
import com.autolos.document.service.DocumentUploadService;
import com.autolos.document.storage.StoragePort;
import com.autolos.messaging.EventPublisher;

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

    private final StoragePort storagePort;
    private final DocumentUploadService uploadService;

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

    @GetMapping("/{storageKeyPrefix}/{fileName}")
    public ResponseEntity<byte[]> getDocument(
            @PathVariable String storageKeyPrefix,
            @PathVariable String fileName) {
        String key = storageKeyPrefix + "/" + fileName;
        byte[] data = storagePort.retrieve(key);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(data);
    }
}
