package com.autolos.application.domain;

import java.time.Instant;

public class StipulationItem {
    private String stipulationCode; // e.g. PROOF_OF_FULL_COVERAGE_INSURANCE
    private StipulationStatus status;
    private String documentId;
    private String verifiedBy;
    private Instant updatedAt;

    public StipulationItem() {}

    public StipulationItem(String stipulationCode) {
        this.stipulationCode = stipulationCode;
        this.status = StipulationStatus.PENDING;
        this.updatedAt = Instant.now();
    }

    public void attachDocument(String documentId) {
        this.documentId = documentId;
        this.status = StipulationStatus.SUBMITTED;
        this.updatedAt = Instant.now();
    }

    public void verify(String underwriterId) {
        this.status = StipulationStatus.VERIFIED;
        this.verifiedBy = underwriterId;
        this.updatedAt = Instant.now();
    }

    public void waive(String underwriterId) {
        this.status = StipulationStatus.WAIVED;
        this.verifiedBy = underwriterId;
        this.updatedAt = Instant.now();
    }

    public String getStipulationCode() { return stipulationCode; }
    public void setStipulationCode(String stipulationCode) { this.stipulationCode = stipulationCode; }

    public StipulationStatus getStatus() { return status; }
    public void setStatus(StipulationStatus status) { this.status = status; }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}