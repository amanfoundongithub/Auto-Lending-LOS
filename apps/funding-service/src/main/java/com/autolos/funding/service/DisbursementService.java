package com.autolos.funding.service;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FundingRequestedPayload;
import com.autolos.contracts.events.LoanFundedPayload;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class DisbursementService {

    private static final Logger log = LoggerFactory.getLogger(DisbursementService.class);

    private final EventPublisher eventPublisher;

    public DisbursementService(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void processDisbursement(FundingRequestedPayload payload) {
        String loanId = "LN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[FUNDING PROCESS START] AppId='{}', LoanId='{}', TotalFinanced='${}'",
                payload.applicationId(), loanId, payload.amountFinanced());

        // Split multi-party disbursements (Dealer, GAP, Warranty)
        List<LoanFundedPayload.DisbursementSplit> splits = new ArrayList<>();

        BigDecimal dealerProceeds = payload.requestedLoanAmount() != null
                ? payload.requestedLoanAmount()
                : payload.amountFinanced();

        splits.add(new LoanFundedPayload.DisbursementSplit(
                "DEALER_PROCEEDS",
                payload.dealerId(),
                dealerProceeds,
                "ACH-DLR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
        ));

        if (payload.gapInsuranceAmount() != null && payload.gapInsuranceAmount().compareTo(BigDecimal.ZERO) > 0) {
            splits.add(new LoanFundedPayload.DisbursementSplit(
                    "GAP_ADMINISTRATOR",
                    "GAP-PROVIDER-01",
                    payload.gapInsuranceAmount(),
                    "ACH-GAP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
            ));
        }

        if (payload.warrantyAmount() != null && payload.warrantyAmount().compareTo(BigDecimal.ZERO) > 0) {
            splits.add(new LoanFundedPayload.DisbursementSplit(
                    "WARRANTY_ADMINISTRATOR",
                    "VSC-PROVIDER-01",
                    payload.warrantyAmount(),
                    "ACH-VSC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
            ));
        }

        splits.forEach(s -> log.info("[DISBURSEMENT SPLIT] Recipient='{}' ({}), Amount='${}', Ref='{}'",
                s.recipientType(), s.recipientId(), s.amount(), s.referenceCode()));

        LoanFundedPayload fundedPayload = new LoanFundedPayload(
                loanId,
                payload.applicationId(),
                payload.dealerId(),
                payload.customerId(),
                payload.vin(),
                payload.amountFinanced(),
                payload.contractApr(),
                payload.tenorMonths(),
                splits,
                payload.contractId(),
                Instant.now()
        );

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<LoanFundedPayload> event = DomainEvent.of(
                "LOAN_FUNDED",
                payload.applicationId(),
                correlationId,
                fundedPayload
        );

        eventPublisher.publish(event);
        log.info("[LOAN_FUNDED EMITTED] LoanId='{}', AppId='{}' -> Ready for LMS/Ledger onboarding",
                loanId, payload.applicationId());
    }
}