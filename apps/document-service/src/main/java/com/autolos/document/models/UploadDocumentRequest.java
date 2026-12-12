package com.autolos.document.models;

public record UploadDocumentRequest(
    String applicationId,
    String documentType,
    String fileName,
    String contentType,
    String uploadedBy
) {}
