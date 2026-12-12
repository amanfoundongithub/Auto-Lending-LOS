package com.autolos.application.domain;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.IncomeVerificationResult;
import com.autolos.contracts.dto.PolicyOverrideRecord;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.enums.ApplicationStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Setter
@Getter
@Document(collection = "loan_applications")
@CompoundIndexes({
        @CompoundIndex(name = "dealer_status_idx", def = "{'dealerId': 1, 'status': 1}")
})
public class LoanApplicationDocument {

    @Id
    private String id;

    @Indexed
    private String dealerId;

    @Indexed
    private String customerId;

    @Indexed
    private ApplicationStatus status;

    private ApplicantDto primaryApplicant;
    private ApplicantDto coApplicant;
    private VehicleDto vehicle;
    private DealStructureDto dealStructure;
    private UnderwritingSnapshot snapshot;
    private List<StipulationItem> stipulations = new ArrayList<>();
    private String contractId;
    private String contractDocumentId;
    private SignatureRecord primarySignatureRecord;
    private SignatureRecord coApplicantSignatureRecord;
    private String loanId;
    private Instant fundedAt;
    private CounterOfferDetails activeCounterOffer;
    private String adverseActionNoticeId;
    private Instant adverseActionGeneratedAt;
    private Instant rateLockExpiresAt;
    private Instant applicationExpiresAt;
    private List<PolicyOverrideRecord> underwriterOverrides = new ArrayList<>();
    private IncomeVerificationResult incomeVerificationResult;

    @Version
    private Long version;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public LoanApplicationDocument() {}

    public LoanApplicationDocument(
            String id,
            String dealerId,
            String customerId,
            ApplicationStatus status,
            ApplicantDto primaryApplicant,
            ApplicantDto coApplicant,
            VehicleDto vehicle,
            DealStructureDto dealStructure,
            UnderwritingSnapshot snapshot,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.dealerId = dealerId;
        this.customerId = customerId;
        this.status = status;
        this.primaryApplicant = primaryApplicant;
        this.coApplicant = coApplicant;
        this.vehicle = vehicle;
        this.dealStructure = dealStructure;
        this.snapshot = snapshot;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public boolean hasCoApplicant() {
        return coApplicant != null && coApplicant.taxId() != null && !coApplicant.taxId().isBlank();
    }

    public boolean isFullySigned() {
        if (!hasCoApplicant()) {
            return primarySignatureRecord != null;
        }
        return primarySignatureRecord != null && coApplicantSignatureRecord != null;
    }

    public boolean areAllStipulationsCleared() {
        if (stipulations == null || stipulations.isEmpty()) {
            return true;
        }
        return stipulations.stream().allMatch(
                s -> s.getStatus() == StipulationStatus.VERIFIED || s.getStatus() == StipulationStatus.WAIVED);
    }


}
