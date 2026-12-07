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

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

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

    @Version
    private Long version;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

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

    public LoanApplicationDocument() {
    }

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

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDealerId() {
        return dealerId;
    }

    public void setDealerId(String dealerId) {
        this.dealerId = dealerId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public ApplicantDto getPrimaryApplicant() {
        return primaryApplicant;
    }

    public void setPrimaryApplicant(ApplicantDto primaryApplicant) {
        this.primaryApplicant = primaryApplicant;
    }

    public ApplicantDto getCoApplicant() {
        return coApplicant;
    }

    public void setCoApplicant(ApplicantDto coApplicant) {
        this.coApplicant = coApplicant;
    }

    public VehicleDto getVehicle() {
        return vehicle;
    }

    public void setVehicle(VehicleDto vehicle) {
        this.vehicle = vehicle;
    }

    public DealStructureDto getDealStructure() {
        return dealStructure;
    }

    public void setDealStructure(DealStructureDto dealStructure) {
        this.dealStructure = dealStructure;
    }

    public UnderwritingSnapshot getSnapshot() {
        return snapshot;
    }

    public void setSnapshot(UnderwritingSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<StipulationItem> getStipulations() {
        return stipulations;
    }

    public void setStipulations(List<StipulationItem> stipulations) {
        this.stipulations = stipulations;
    }

    public boolean areAllStipulationsCleared() {
        if (stipulations == null || stipulations.isEmpty()) {
            return true;
        }
        return stipulations.stream().allMatch(
                s -> s.getStatus() == StipulationStatus.VERIFIED || s.getStatus() == StipulationStatus.WAIVED);
    }

    public String getContractId() {
        return contractId;
    }

    public void setContractId(String contractId) {
        this.contractId = contractId;
    }

    public String getContractDocumentId() {
        return contractDocumentId;
    }

    public void setContractDocumentId(String contractDocumentId) {
        this.contractDocumentId = contractDocumentId;
    }

    public String getLoanId() {
        return loanId;
    }

    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }

    public Instant getFundedAt() {
        return fundedAt;
    }

    public void setFundedAt(Instant fundedAt) {
        this.fundedAt = fundedAt;
    }

    public CounterOfferDetails getActiveCounterOffer() {
        return activeCounterOffer;
    }

    public void setActiveCounterOffer(CounterOfferDetails activeCounterOffer) {
        this.activeCounterOffer = activeCounterOffer;
    }

    public SignatureRecord getPrimarySignatureRecord() {
        return primarySignatureRecord;
    }

    public void setPrimarySignatureRecord(SignatureRecord primarySignatureRecord) {
        this.primarySignatureRecord = primarySignatureRecord;
    }

    public SignatureRecord getCoApplicantSignatureRecord() {
        return coApplicantSignatureRecord;
    }

    public void setCoApplicantSignatureRecord(SignatureRecord coApplicantSignatureRecord) {
        this.coApplicantSignatureRecord = coApplicantSignatureRecord;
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

    public String getAdverseActionNoticeId() {
        return adverseActionNoticeId;
    }

    public void setAdverseActionNoticeId(String adverseActionNoticeId) {
        this.adverseActionNoticeId = adverseActionNoticeId;
    }

    public Instant getAdverseActionGeneratedAt() {
        return adverseActionGeneratedAt;
    }

    public void setAdverseActionGeneratedAt(Instant adverseActionGeneratedAt) {
        this.adverseActionGeneratedAt = adverseActionGeneratedAt;
    }

    public Instant getRateLockExpiresAt() {
        return rateLockExpiresAt;
    }

    public void setRateLockExpiresAt(Instant rateLockExpiresAt) {
        this.rateLockExpiresAt = rateLockExpiresAt;
    }

    public Instant getApplicationExpiresAt() {
        return applicationExpiresAt;
    }

    public void setApplicationExpiresAt(Instant applicationExpiresAt) {
        this.applicationExpiresAt = applicationExpiresAt;
    }

    public List<PolicyOverrideRecord> getUnderwriterOverrides() {
        return underwriterOverrides;
    }

    public void setUnderwriterOverrides(List<PolicyOverrideRecord> underwriterOverrides) {
        this.underwriterOverrides = underwriterOverrides;
    }

    public IncomeVerificationResult getIncomeVerificationResult() {
        return incomeVerificationResult;
    }

    public void setIncomeVerificationResult(IncomeVerificationResult incomeVerificationResult) {
        this.incomeVerificationResult = incomeVerificationResult;
    }

}