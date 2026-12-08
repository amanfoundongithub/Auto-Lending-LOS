package com.autolos.funding.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "funded_loans")
public class FundedLoanDocument {

    @Id
    private String id; // Loan ID, e.g., "LN-5588F3D8"

    @Indexed
    private String applicationId;

    @Indexed
    private String dealerId;

    private String customerId;
    private String vin;

    private BigDecimal loanAmount;
    private BigDecimal apr;
    private int tenorMonths;
    private BigDecimal monthlyPayment;

    private BigDecimal upfrontDealerReservePaid;
    private LocalDate fundedDate;
    private boolean recourseActive;
    private boolean satisfied;

    private LocalDate payoffDate;
    private BigDecimal payoffAmount;
    private String payoffSource;
    private BigDecimal clawbackAmountAssessed;
    private String clawbackLedgerTxId;

    private Instant createdAt;
    private Instant updatedAt;

    public FundedLoanDocument() {}

    public FundedLoanDocument(
            String id,
            String applicationId,
            String dealerId,
            String customerId,
            String vin,
            BigDecimal loanAmount,
            BigDecimal apr,
            int tenorMonths,
            BigDecimal monthlyPayment,
            BigDecimal upfrontDealerReservePaid,
            LocalDate fundedDate) {
        this.id = id;
        this.applicationId = applicationId;
        this.dealerId = dealerId;
        this.customerId = customerId;
        this.vin = vin;
        this.loanAmount = loanAmount;
        this.apr = apr;
        this.tenorMonths = tenorMonths;
        this.monthlyPayment = monthlyPayment;
        this.upfrontDealerReservePaid = upfrontDealerReservePaid;
        this.fundedDate = fundedDate != null ? fundedDate : LocalDate.now();
        this.recourseActive = upfrontDealerReservePaid != null && upfrontDealerReservePaid.compareTo(BigDecimal.ZERO) > 0;
        this.satisfied = false;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId; }

    public String getDealerId() { return dealerId; }
    public void setDealerId(String dealerId) { this.dealerId = dealerId; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }

    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal loanAmount) { this.loanAmount = loanAmount; }

    public BigDecimal getApr() { return apr; }
    public void setApr(BigDecimal apr) { this.apr = apr; }

    public int getTenorMonths() { return tenorMonths; }
    public void setTenorMonths(int tenorMonths) { this.tenorMonths = tenorMonths; }

    public BigDecimal getMonthlyPayment() { return monthlyPayment; }
    public void setMonthlyPayment(BigDecimal monthlyPayment) { this.monthlyPayment = monthlyPayment; }

    public BigDecimal getUpfrontDealerReservePaid() { return upfrontDealerReservePaid; }
    public void setUpfrontDealerReservePaid(BigDecimal upfrontDealerReservePaid) { this.upfrontDealerReservePaid = upfrontDealerReservePaid; }

    public LocalDate getFundedDate() { return fundedDate; }
    public void setFundedDate(LocalDate fundedDate) { this.fundedDate = fundedDate; }

    public boolean isRecourseActive() { return recourseActive; }
    public void setRecourseActive(boolean recourseActive) { this.recourseActive = recourseActive; }

    public boolean isSatisfied() { return satisfied; }
    public void setSatisfied(boolean satisfied) { this.satisfied = satisfied; }

    public LocalDate getPayoffDate() { return payoffDate; }
    public void setPayoffDate(LocalDate payoffDate) { this.payoffDate = payoffDate; }

    public BigDecimal getPayoffAmount() { return payoffAmount; }
    public void setPayoffAmount(BigDecimal payoffAmount) { this.payoffAmount = payoffAmount; }

    public String getPayoffSource() { return payoffSource; }
    public void setPayoffSource(String payoffSource) { this.payoffSource = payoffSource; }

    public BigDecimal getClawbackAmountAssessed() { return clawbackAmountAssessed; }
    public void setClawbackAmountAssessed(BigDecimal clawbackAmountAssessed) { this.clawbackAmountAssessed = clawbackAmountAssessed; }

    public String getClawbackLedgerTxId() { return clawbackLedgerTxId; }
    public void setClawbackLedgerTxId(String clawbackLedgerTxId) { this.clawbackLedgerTxId = clawbackLedgerTxId; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}