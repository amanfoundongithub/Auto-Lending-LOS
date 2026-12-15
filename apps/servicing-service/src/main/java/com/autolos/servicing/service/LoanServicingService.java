package com.autolos.servicing.service;

import com.autolos.contracts.events.LoanFundedPayload;
import com.autolos.contracts.events.CustomerExposureUpdatedPayload;
import com.autolos.contracts.events.CustomerMergedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.EventPublisher;
import com.autolos.servicing.domain.LoanAccount;
import com.autolos.servicing.repository.LoanAccountRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LoanServicingService {
    private static final Logger log = LoggerFactory.getLogger(LoanServicingService.class);
    private static final BigDecimal TWELVE_HUNDRED = new BigDecimal("1200");
    private final LoanAccountRepository repository;
    private final EventPublisher eventPublisher;

    public LoanServicingService(LoanAccountRepository repository) {
        this(repository, null);
    }

    @Autowired
    public LoanServicingService(LoanAccountRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public LoanAccount openAccount(LoanFundedPayload funded) {
        LoanAccount account = repository.findById(funded.loanId()).orElseGet(() -> {
            if (funded.amountFinanced() == null || funded.amountFinanced().signum() <= 0
                    || funded.tenorMonths() <= 0 || funded.contractApr() == null
                    || funded.contractApr().signum() < 0) {
                throw new IllegalArgumentException("Funded loan has invalid principal, APR, or term");
            }
            Instant opened = funded.fundedAt() != null ? funded.fundedAt() : Instant.now();
            LocalDate fundedDate = opened.atZone(java.time.ZoneOffset.UTC).toLocalDate();
            LoanAccount newAccount = new LoanAccount();
            newAccount.setLoanId(funded.loanId());
            newAccount.setApplicationId(funded.applicationId());
            newAccount.setCustomerId(funded.customerId());
            newAccount.setDealerId(funded.dealerId());
            newAccount.setVin(funded.vin());
            newAccount.setOriginalPrincipal(funded.amountFinanced().setScale(2, RoundingMode.HALF_UP));
            newAccount.setPrincipalBalance(newAccount.getOriginalPrincipal());
            newAccount.setApr(funded.contractApr());
            newAccount.setTermMonths(funded.tenorMonths());
            newAccount.setScheduledPayment(calculatePayment(newAccount.getPrincipalBalance(), newAccount.getApr(), newAccount.getTermMonths()));
            newAccount.setNextDueDate(fundedDate.plusMonths(1));
            newAccount.setStatus("ACTIVE");
            newAccount.setOpenedAt(opened);
            newAccount.setUpdatedAt(Instant.now());
            newAccount.setPayments(new ArrayList<>());
            return repository.save(newAccount);
        });
        publishCustomerExposureSnapshot(account.getCustomerId());
        return account;
    }

    public LoanAccount getAccount(String loanId) {
        return repository.findById(loanId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan account not found"));
    }

    public LoanAccount postPayment(String loanId, BigDecimal amount, LocalDate paymentDate) {
        LoanAccount account = getAccount(loanId);
        if (!"ACTIVE".equals(account.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Loan account is not active");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount must be positive");
        }
        LocalDate effectiveDate = paymentDate != null ? paymentDate : LocalDate.now();
        BigDecimal interest = account.getPrincipalBalance()
                .multiply(account.getApr()).divide(TWELVE_HUNDRED, 12, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal due = account.getPrincipalBalance().add(interest);
        BigDecimal paid = amount.setScale(2, RoundingMode.HALF_UP);
        if (paid.compareTo(interest) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment must cover at least the accrued monthly interest");
        }
        if (paid.compareTo(due) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment exceeds the amount required to pay off the loan");
        }
        BigDecimal principalPaid = paid.subtract(interest).min(account.getPrincipalBalance());
        BigDecimal balance = account.getPrincipalBalance().subtract(principalPaid).setScale(2, RoundingMode.HALF_UP);
        account.getPayments().add(new LoanAccount.PaymentRecord(
                "PAY-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                paid, effectiveDate, interest, principalPaid, balance));
        account.setPrincipalBalance(balance);
        account.setStatus(balance.signum() == 0 ? "PAID_OFF" : "ACTIVE");
        if (balance.signum() > 0) {
            account.setNextDueDate((account.getNextDueDate() != null ? account.getNextDueDate() : effectiveDate).plusMonths(1));
        }
        account.setUpdatedAt(Instant.now());
        LoanAccount saved = repository.save(account);
        publishCustomerExposureSnapshot(saved.getCustomerId());
        return saved;
    }

    public void reassignCustomerLoans(CustomerMergedPayload merge) {
        if (merge == null || merge.duplicateCustomerId() == null || merge.survivingCustomerId() == null) return;
        for (LoanAccount account : repository.findByCustomerId(merge.duplicateCustomerId())) {
            account.setCustomerId(merge.survivingCustomerId());
            account.setUpdatedAt(Instant.now());
            repository.save(account);
        }
        publishCustomerExposureSnapshot(merge.survivingCustomerId());
        publishCustomerExposureSnapshot(merge.duplicateCustomerId());
    }

    private void publishCustomerExposureSnapshot(String customerId) {
        if (eventPublisher == null || customerId == null || customerId.isBlank()) return;

        List<LoanAccount> activeAccounts = repository.findByCustomerIdAndStatus(customerId, "ACTIVE");
        BigDecimal exposure = activeAccounts.stream()
            .map(LoanAccount::getPrincipalBalance)
            .filter(balance -> balance != null && balance.signum() > 0)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        CustomerExposureUpdatedPayload payload = new CustomerExposureUpdatedPayload(
            customerId,
            activeAccounts.stream().map(LoanAccount::getLoanId).toList(),
            exposure,
            Instant.now());

        try {
            eventPublisher.publish(DomainEvent.of("CUSTOMER_EXPOSURE_UPDATED", customerId, null, payload));
        } catch (RuntimeException exception) {
            // The servicing write has committed; a messaging outage must not cause a payment retry.
            log.error("Could not publish exposure snapshot for customerId={}", customerId, exception);
        }
    }

    private BigDecimal calculatePayment(BigDecimal principal, BigDecimal apr, int months) {
        BigDecimal monthlyRate = apr.divide(TWELVE_HUNDRED, 16, RoundingMode.HALF_UP);
        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        double rate = monthlyRate.doubleValue();
        double payment = principal.doubleValue() * rate / (1 - Math.pow(1 + rate, -months));
        return BigDecimal.valueOf(payment).setScale(2, RoundingMode.HALF_UP);
    }
}
