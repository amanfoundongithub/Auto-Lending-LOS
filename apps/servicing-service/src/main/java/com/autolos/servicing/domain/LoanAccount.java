package com.autolos.servicing.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "serviced_loan_accounts")
public class LoanAccount {
    @Id
    private String loanId;
    @Indexed
    private String applicationId;
    @Indexed
    private String customerId;
    private String dealerId;
    private String vin;
    private BigDecimal originalPrincipal;
    private BigDecimal principalBalance;
    private BigDecimal apr;
    private int termMonths;
    private BigDecimal scheduledPayment;
    private LocalDate nextDueDate;
    private String status;
    private List<PaymentRecord> payments = new ArrayList<>();
    private Instant openedAt;
    private Instant updatedAt;

    public LoanAccount() {}

    public String getLoanId() { return loanId; }
    public void setLoanId(String loanId) { this.loanId = loanId; }
    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getDealerId() { return dealerId; }
    public void setDealerId(String dealerId) { this.dealerId = dealerId; }
    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }
    public BigDecimal getOriginalPrincipal() { return originalPrincipal; }
    public void setOriginalPrincipal(BigDecimal originalPrincipal) { this.originalPrincipal = originalPrincipal; }
    public BigDecimal getPrincipalBalance() { return principalBalance; }
    public void setPrincipalBalance(BigDecimal principalBalance) { this.principalBalance = principalBalance; }
    public BigDecimal getApr() { return apr; }
    public void setApr(BigDecimal apr) { this.apr = apr; }
    public int getTermMonths() { return termMonths; }
    public void setTermMonths(int termMonths) { this.termMonths = termMonths; }
    public BigDecimal getScheduledPayment() { return scheduledPayment; }
    public void setScheduledPayment(BigDecimal scheduledPayment) { this.scheduledPayment = scheduledPayment; }
    public LocalDate getNextDueDate() { return nextDueDate; }
    public void setNextDueDate(LocalDate nextDueDate) { this.nextDueDate = nextDueDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<PaymentRecord> getPayments() { return payments; }
    public void setPayments(List<PaymentRecord> payments) { this.payments = payments; }
    public Instant getOpenedAt() { return openedAt; }
    public void setOpenedAt(Instant openedAt) { this.openedAt = openedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public record PaymentRecord(String paymentId, BigDecimal amount, LocalDate paymentDate,
                                BigDecimal interestPaid, BigDecimal principalPaid, BigDecimal balanceAfter) {}
}
