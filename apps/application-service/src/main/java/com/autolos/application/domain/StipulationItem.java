package com.autolos.application.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Setter
@Getter
public class StipulationItem {

    private String stipulationCode;
    private StipulationStatus status;
    private String documentId;
    private String verifiedBy;
    private Instant updatedAt;
    private String underwriterNotes;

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

    public void verify(String underwriterId, String underwriterNotes) {
        this.status = StipulationStatus.VERIFIED;
        this.underwriterNotes = underwriterNotes;
        this.verifiedBy = underwriterId;
        this.updatedAt = Instant.now();
    }

    public void waive(String underwriterId, String underwriterNotes) {
        this.status = StipulationStatus.WAIVED;
        this.verifiedBy = underwriterId;
        this.underwriterNotes = underwriterNotes;
        this.updatedAt = Instant.now();
    }

}
