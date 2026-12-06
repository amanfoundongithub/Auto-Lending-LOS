package com.autolos.document.domain;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "documents")
public class DocumentMetadata {

    @Id
    private String id;                       // Internal MongoDB ObjectId or documentId
    private String documentId;               // Public domain ID (e.g., DOC-4D4B4343 or AAN-3A81BF20)
    private String applicationId;            // Parent loan application (e.g., APP-E7BF6205)
    private String documentType;             // Category: "PROOF_OF_FULL_COVERAGE_INSURANCE", "PROMISSORY_NOTE", "ADVERSE_ACTION_NOTICE"
    private String fileName;                 // Original or generated file name ("AAN_Notice.txt", "insurance_binder.pdf")
    private String contentType;              // MIME type: "application/pdf", "text/plain", "image/png"
    private Long fileSizeBytes;              // Size of file in bytes (for download headers and quota checks)
    private String storageLocation;          // S3/MinIO bucket path or disk key ("buckets/autolos-docs/APP-XXXX/...")
    private String uploadedBy;               // "DEALER-USER", "SYSTEM", "UW-SARAH"
    private Instant createdAt;               // Audit timestamp

    public DocumentMetadata() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId; }

    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getStorageLocation() { return storageLocation; }
    public void setStorageLocation(String storageLocation) { this.storageLocation = storageLocation; }

    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}