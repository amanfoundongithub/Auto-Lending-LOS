package com.autolos.funding.domain;

import com.autolos.contracts.enums.TitleDefectType;
import com.autolos.contracts.enums.TitlePerfectionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "vehicle_title_records")
@CompoundIndex(name = "status_sla_idx", def = "{'status': 1, 'perfectionDeadline': 1}")
public class VehicleTitleRecord {

    @Id
    private String id; // TIT-{loanId}

    @Indexed(unique = true)
    private String loanId;

    @Indexed
    private String dealerId;

    @Indexed
    private String vin;

    private String stateCode;
    private TitlePerfectionStatus status;

    private LocalDate fundedDate;
    private LocalDate perfectionDeadline;       // fundedDate + 30 days
    private LocalDate buybackRecourseDeadline;  // fundedDate + 60 days

    // DMV Perfection Fields
    private String stateTitleNumber;
    private String eltLienholderCode;
    private LocalDate lienRecordedDate;
    private Integer lienSequenceNumber;

    // Defect & Cure Tracking
    private TitleDefectType currentDefectType;
    private String currentDefectNotes;
    private List<DefectEventLog> defectHistory = new ArrayList<>();

    // Recourse Buyback
    private BigDecimal outstandingLoanBalance;
    private String buybackDemandNoticeId;
    private Instant buybackDemandedAt;

    private Instant createdAt;
    private Instant updatedAt;

    public VehicleTitleRecord() {}

    public VehicleTitleRecord(
            String loanId,
            String dealerId,
            String vin,
            String stateCode,
            LocalDate fundedDate,
            BigDecimal loanBalance) {
        this.id = "TIT-" + loanId;
        this.loanId = loanId;
        this.dealerId = dealerId;
        this.vin = vin;
        this.stateCode = stateCode != null ? stateCode.toUpperCase() : "TX";
        this.fundedDate = fundedDate != null ? fundedDate : LocalDate.now();
        this.perfectionDeadline = this.fundedDate.plusDays(30);
        this.buybackRecourseDeadline = this.fundedDate.plusDays(60);
        this.status = TitlePerfectionStatus.PENDING;
        this.outstandingLoanBalance = loanBalance != null ? loanBalance : BigDecimal.ZERO;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public record DefectEventLog(
            TitleDefectType type,
            String notes,
            Instant loggedAt,
            String curedBy,
            Instant curedAt
    ) {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLoanId() { return loanId; }
    public void setLoanId(String loanId) { this.loanId = loanId; }

    public String getDealerId() { return dealerId; }
    public void setDealerId(String dealerId) { this.dealerId = dealerId; }

    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }

    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }

    public TitlePerfectionStatus getStatus() { return status; }
    public void setStatus(TitlePerfectionStatus status) { this.status = status; }

    public LocalDate getFundedDate() { return fundedDate; }
    public void setFundedDate(LocalDate fundedDate) { this.fundedDate = fundedDate; }

    public LocalDate getPerfectionDeadline() { return perfectionDeadline; }
    public void setPerfectionDeadline(LocalDate perfectionDeadline) { this.perfectionDeadline = perfectionDeadline; }

    public LocalDate getBuybackRecourseDeadline() { return buybackRecourseDeadline; }
    public void setBuybackRecourseDeadline(LocalDate buybackRecourseDeadline) { this.buybackRecourseDeadline = buybackRecourseDeadline; }

    public String getStateTitleNumber() { return stateTitleNumber; }
    public void setStateTitleNumber(String stateTitleNumber) { this.stateTitleNumber = stateTitleNumber; }

    public String getEltLienholderCode() { return eltLienholderCode; }
    public void setEltLienholderCode(String eltLienholderCode) { this.eltLienholderCode = eltLienholderCode; }

    public LocalDate getLienRecordedDate() { return lienRecordedDate; }
    public void setLienRecordedDate(LocalDate lienRecordedDate) { this.lienRecordedDate = lienRecordedDate; }

    public Integer getLienSequenceNumber() { return lienSequenceNumber; }
    public void setLienSequenceNumber(Integer lienSequenceNumber) { this.lienSequenceNumber = lienSequenceNumber; }

    public TitleDefectType getCurrentDefectType() { return currentDefectType; }
    public void setCurrentDefectType(TitleDefectType currentDefectType) { this.currentDefectType = currentDefectType; }

    public String getCurrentDefectNotes() { return currentDefectNotes; }
    public void setCurrentDefectNotes(String currentDefectNotes) { this.currentDefectNotes = currentDefectNotes; }

    public List<DefectEventLog> getDefectHistory() { return defectHistory; }
    public void setDefectHistory(List<DefectEventLog> defectHistory) { this.defectHistory = defectHistory; }

    public BigDecimal getOutstandingLoanBalance() { return outstandingLoanBalance; }
    public void setOutstandingLoanBalance(BigDecimal outstandingLoanBalance) { this.outstandingLoanBalance = outstandingLoanBalance; }

    public String getBuybackDemandNoticeId() { return buybackDemandNoticeId; }
    public void setBuybackDemandNoticeId(String buybackDemandNoticeId) { this.buybackDemandNoticeId = buybackDemandNoticeId; }

    public Instant getBuybackDemandedAt() { return buybackDemandedAt; }
    public void setBuybackDemandedAt(Instant buybackDemandedAt) { this.buybackDemandedAt = buybackDemandedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}