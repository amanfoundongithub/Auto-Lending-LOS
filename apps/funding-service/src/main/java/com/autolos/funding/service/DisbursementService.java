package com.autolos.funding.service;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FundingRequestedPayload;
import com.autolos.contracts.events.LoanFundedPayload;
import com.autolos.contracts.dto.DealerSettlementInstructionsDto;
import com.autolos.funding.domain.FundedLoanDocument;
import com.autolos.funding.repository.FundedLoanRepository;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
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
    private final FundedLoanRepository fundedLoanRepository;
    private final DealerSettlementInstructionsClient settlementInstructionsClient;

    public DisbursementService(
            EventPublisher eventPublisher,
            FundedLoanRepository fundedLoanRepository,
            DealerSettlementInstructionsClient settlementInstructionsClient) {
        this.eventPublisher = eventPublisher;
        this.fundedLoanRepository = fundedLoanRepository;
        this.settlementInstructionsClient = settlementInstructionsClient;
    }

    public void processDisbursement(FundingRequestedPayload payload) {
        FundedLoanDocument existingLoan = fundedLoanRepository.findByApplicationId(payload.applicationId())
                .orElse(null);
        String loanId = existingLoan != null
                ? existingLoan.getId()
                : "LN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[FUNDING PROCESS START] AppId='{}', LoanId='{}', TotalFinanced='${}'",
                payload.applicationId(), loanId, payload.amountFinanced());

        DealerSettlementInstructionsDto settlement = settlementInstructionsClient.getInstructions(payload.dealerId());

        List<LoanFundedPayload.DisbursementSplit> splits = new ArrayList<>();

        // 1. Dealer Wholesale Vehicle Proceeds (Inventory Cost Payout)
        BigDecimal vehicleProceeds = payload.requestedLoanAmount() != null
                ? payload.requestedLoanAmount()
                : payload.amountFinanced();

        BigDecimal holdbackPercent = settlement.holdbackReservePercent() == null
                ? BigDecimal.ZERO
                : settlement.holdbackReservePercent().max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));
        BigDecimal holdbackAmount = vehicleProceeds.multiply(holdbackPercent)
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal dealerVehiclePayout = vehicleProceeds.subtract(holdbackAmount).max(BigDecimal.ZERO);

        if (dealerVehiclePayout.compareTo(BigDecimal.ZERO) > 0) {
            splits.add(new LoanFundedPayload.DisbursementSplit(
                    "DEALER_VEHICLE_PROCEEDS",
                    settlement.accountVaultToken(),
                    dealerVehiclePayout,
                    "ACH-DLR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
            ));
        }
        if (holdbackAmount.compareTo(BigDecimal.ZERO) > 0) {
            splits.add(new LoanFundedPayload.DisbursementSplit(
                    "DEALER_HOLDBACK_ESCROW",
                    payload.dealerId(),
                    holdbackAmount,
                    "HOLD-DLR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
            ));
        }

        // 2. Dealer Finance Reserve Bonus (F&I Interest Rate Markup Participation)
        if (payload.dealerReserveAmount() != null && payload.dealerReserveAmount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal clawbackBalance = settlement.epoClawbackBalance() == null
                    ? BigDecimal.ZERO : settlement.epoClawbackBalance().max(BigDecimal.ZERO);
            BigDecimal clawbackDeduction = payload.dealerReserveAmount().min(clawbackBalance);
            BigDecimal dealerReservePayout = payload.dealerReserveAmount().subtract(clawbackDeduction);

            if (dealerReservePayout.compareTo(BigDecimal.ZERO) > 0) {
                String reserveRef = "ACH-RSV-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
                splits.add(new LoanFundedPayload.DisbursementSplit(
                        "DEALER_FINANCE_RESERVE",
                        settlement.accountVaultToken(),
                        dealerReservePayout,
                        reserveRef
                ));
            }
            if (clawbackDeduction.compareTo(BigDecimal.ZERO) > 0) {
                splits.add(new LoanFundedPayload.DisbursementSplit(
                        "DEALER_EPO_CLAWBACK",
                        payload.dealerId(),
                        clawbackDeduction,
                        "CLAWBACK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
                ));
            }

            int recourseDays = payload.reserveRecourseDays() != null ? payload.reserveRecourseDays() : 90;
            Instant recourseExpiry = Instant.now().plus(recourseDays, ChronoUnit.DAYS);

            log.info("[DEALER RESERVE DISBURSEMENT] Dealer='{}', GrossReserve='${}', NetPayout='${}', "
                            + "ClawbackDeduction='${}', RecourseDays={}, RecourseExpires='{}'",
                    payload.dealerId(), payload.dealerReserveAmount(), dealerReservePayout, clawbackDeduction,
                    recourseDays, recourseExpiry);
        }

        // 3. Direct Prior Lienholder Settlement (Satisfies existing vehicle lien to clear title)
        if (payload.priorLienholderPayoffAmount() != null 
                && payload.priorLienholderPayoffAmount().compareTo(BigDecimal.ZERO) > 0) {
            String priorLienholder = (payload.priorLienholderName() != null && !payload.priorLienholderName().isBlank())
                    ? payload.priorLienholderName()
                    : "PRIOR-LIENHOLDER-BANK";
            String payoffRef = "FEDWIRE-PAYOFF-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

            splits.add(new LoanFundedPayload.DisbursementSplit(
                    "PRIOR_LIENHOLDER_PAYOFF",
                    priorLienholder,
                    payload.priorLienholderPayoffAmount(),
                    payoffRef
            ));
            log.info("[PRIOR LIENHOLDER DISBURSEMENT] Lienholder='{}', Acct='{}', PayoffAmount='${}', Ref='{}'",
                    priorLienholder, payload.priorLienholderAccountNumber(), payload.priorLienholderPayoffAmount(), payoffRef);
        }

        // 4. GAP Insurance Administrator Premium
        if (payload.gapInsuranceAmount() != null && payload.gapInsuranceAmount().compareTo(BigDecimal.ZERO) > 0) {
            splits.add(new LoanFundedPayload.DisbursementSplit(
                    "GAP_ADMINISTRATOR",
                    "GAP-PROVIDER-01",
                    payload.gapInsuranceAmount(),
                    "ACH-GAP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
            ));
        }

        // 5. Extended Warranty / VSC Administrator Premium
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

        if (existingLoan == null) {
            FundedLoanDocument fundedLoan = new FundedLoanDocument(
                    loanId,
                    payload.applicationId(),
                    payload.dealerId(),
                    payload.customerId(),
                    payload.vin(),
                    payload.amountFinanced(),
                    payload.contractApr(),
                    payload.tenorMonths(),
                    null,
                    payload.dealerReserveAmount(),
                    LocalDate.now()
            );
            if (payload.reserveRecourseDays() != null) {
                fundedLoan.setRecourseActive(payload.reserveRecourseDays() > 0
                        && payload.dealerReserveAmount() != null
                        && payload.dealerReserveAmount().compareTo(BigDecimal.ZERO) > 0);
            }
            fundedLoanRepository.save(fundedLoan);
        }

        eventPublisher.publish(event);
        log.info("[LOAN_FUNDED EMITTED] LoanId='{}', AppId='{}' -> Ready for LMS/Ledger onboarding",
                loanId, payload.applicationId());
    }
}
