package com.autolos.funding.service;

import com.autolos.contracts.dto.EarlyPayoffRequest;
import com.autolos.contracts.dto.EarlyPayoffResult;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.RecourseClawbackPayload;
import com.autolos.funding.domain.FundedLoanDocument;
import com.autolos.funding.repository.FundedLoanRepository;
import com.autolos.messaging.EventPublisher;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RecourseClawbackService {

    private static final Logger log = LoggerFactory.getLogger(RecourseClawbackService.class);
    private static final long STATUTORY_RECOURSE_DAYS = 90;

    private final FundedLoanRepository repository;
    private final EventPublisher eventPublisher;

    public RecourseClawbackService(FundedLoanRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public FundedLoanDocument registerFundedLoan(FundedLoanDocument doc) {
        return repository.save(doc);
    }

    public EarlyPayoffResult processEarlyPayoff(String loanId, EarlyPayoffRequest request) {
        if (request.loanId() != null && !loanId.equals(request.loanId())) {
            throw new IllegalArgumentException("Path loan ID does not match request loan ID");
        }

        FundedLoanDocument loan = repository.findById(loanId)
                .orElseThrow(() -> new IllegalArgumentException("Funded loan not found: " + loanId));

        if (loan.isSatisfied()) {
            throw new IllegalStateException("Loan " + loanId + " is already marked SATISFIED");
        }

        LocalDate effectivePayoffDate = request.payoffDate() != null ? request.payoffDate() : LocalDate.now();
        LocalDate fundedDate = loan.getFundedDate() != null ? loan.getFundedDate() : effectivePayoffDate;

        long daysActive = ChronoUnit.DAYS.between(fundedDate, effectivePayoffDate);
        if (daysActive < 0) {
            throw new IllegalArgumentException("Payoff date cannot be before funded date");
        }

        BigDecimal originalReserve = loan.getUpfrontDealerReservePaid() != null
                ? loan.getUpfrontDealerReservePaid()
                : BigDecimal.ZERO;

        boolean recourseTriggered = loan.isRecourseActive()
                && daysActive <= STATUTORY_RECOURSE_DAYS
                && originalReserve.compareTo(BigDecimal.ZERO) > 0;

        BigDecimal clawbackAmount = BigDecimal.ZERO;
        String ledgerTxId = null;

        if (recourseTriggered) {
            clawbackAmount = originalReserve;

            log.warn("[90-DAY EPO RECOURSE ASSESSED] LoanId='{}', DealerId='{}', DaysActive={}, ClawbackAmount=${}",
                    loan.getId(), loan.getDealerId(), daysActive, clawbackAmount);
        } else {
            log.info("[NORMAL LOAN SATISFACTION] LoanId='{}', DealerId='{}', DaysActive={}, Recourse=EXPIRED",
                    loan.getId(), loan.getDealerId(), daysActive);
        }

        loan.setSatisfied(true);
        loan.setRecourseActive(false);
        loan.setPayoffDate(effectivePayoffDate);
        loan.setPayoffAmount(request.payoffAmount());
        loan.setPayoffSource(request.payoffSource());
        loan.setClawbackAmountAssessed(clawbackAmount);
        loan.setClawbackLedgerTxId(ledgerTxId);
        loan.setUpdatedAt(Instant.now());

        repository.save(loan);

        if (clawbackAmount.compareTo(BigDecimal.ZERO) > 0) {
            Instant triggeredAt = Instant.now();
            eventPublisher.publish(DomainEvent.of(
                "funding.recourse.clawback.triggered",
                loan.getDealerId(),
                null,
                new RecourseClawbackPayload(loan.getId(), loan.getDealerId(), clawbackAmount, triggeredAt)
            ));
        }

        return new EarlyPayoffResult(
                loan.getId(),
                loan.getDealerId(),
                fundedDate,
                effectivePayoffDate,
                daysActive,
                recourseTriggered,
                originalReserve,
                clawbackAmount,
                ledgerTxId,
                Instant.now()
        );
    }
}
