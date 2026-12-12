package com.autolos.document.domain;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "documents")
public class DocumentMetadata {

    @Id
    private String id;                        // Internal MongoDB ObjectId or documentId

    private String  documentId;               // Public domain ID (e.g., DOC-4D4B4343 or AAN-3A81BF20)
    private String  applicationId;            // Parent loan application (e.g., APP-E7BF6205)
    private String  documentType;             // Category: "PROOF_OF_FULL_COVERAGE_INSURANCE", "PROMISSORY_NOTE", "ADVERSE_ACTION_NOTICE"
    private String  fileName;                 // Original or generated file name ("AAN_Notice.txt", "insurance_binder.pdf")
    private String  contentType;              // MIME type: "application/pdf", "text/plain", "image/png"
    private Long    fileSizeBytes;            // Size of file in bytes (for download headers and quota checks)
    private String  storageLocation;          // S3/MinIO bucket path or disk key ("buckets/autolos-docs/APP-XXXX/...")
    private String  uploadedBy;               // "DEALER-USER", "SYSTEM", "UW-SARAH"
    private Instant createdAt;                // Audit timestamp

    public DocumentMetadata(
            String documentId,
            String applicationId,
            String documentType,
            String fileName,
            String contentType,
            Long fileSizeBytes,
            String storageLocation,
            String uploadedBy) {
        this.documentId = documentId;
        this.applicationId = applicationId;
        this.documentType = documentType;
        this.fileName = fileName;
        this.contentType = contentType;
        this.fileSizeBytes = fileSizeBytes;
        this.storageLocation = storageLocation;
        this.uploadedBy = uploadedBy;
        this.createdAt = Instant.now();
    }

}
