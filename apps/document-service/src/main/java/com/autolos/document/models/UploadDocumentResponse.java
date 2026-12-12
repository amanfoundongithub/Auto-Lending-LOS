package com.autolos.document.models;

public record UploadDocumentResponse(
    String applicationId,
    String documentId,
    String storageKey,
    String documentType,
    String status
) {}
