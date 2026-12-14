package com.autolos.application.domain;

import com.autolos.contracts.enums.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Document(collection = "applications")
@AllArgsConstructor
public class ApplicationDocument {

    @Id
    private String id;

    @Version
    private Long version;

    @Indexed
    private ApplicationStatus status;

    // Applicants for the loan
    private ApplicantDetails primaryApplicant;
    private List<ApplicantDetails> coApplicants = new ArrayList<>();

    // Dealer details
    private DealerDetails dealerDetails;

    // Vehicle details
    private VehicleDetails vehicleDetails;

    // Dealer options provided by dealer
    private List<DealerOptionDetails> dealerOptions = new ArrayList<>();
    private String selectedDealScenarioId;

    // Consent records for reference
    private ConsentAuditDetails consentDetails;

    private String submittedByUserId;

    // Loan & lifecycle processing
    private List<StipulationItem> stipulations = new ArrayList<>();
    private UnderwritingSnap underwritingSnapshot;
    private List<SignatureRecord> signatures = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    private Instant submittedAt;

    @Indexed
    private Instant expiresAt;

    public ApplicationDocument() {
        this.status = ApplicationStatus.DRAFT;
        this.expiresAt = Instant.now().plus(14, ChronoUnit.DAYS);
    }




}
