package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationFundingService;
import com.autolos.application.service.FraudHoldGuard;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.TradeInDetailsDto;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FundingRequestedPayload;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationFundingServiceImpl implements ApplicationFundingService {

    private final ApplicationRepository repository;
    private final EventPublisher            eventPublisher;
    private final ApplicationMapper         mapper;

    @Override
    public ApplicationResponse requestFunding(String applicationId) {
        ApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        FraudHoldGuard.requireNoHold(doc);
        if (doc.getStatus() != ApplicationStatus.CONTRACT_SIGNED) {
            throw new IllegalStateException(
                "Application must be in CONTRACT_SIGNED state to request funding. Current: " + doc.getStatus());
        }

        doc.setStatus(ApplicationStatus.FUNDING_PENDING);
        doc.setUpdatedAt(Instant.now());
        ApplicationDocument saved = repository.save(doc);

        TradeInDetailsDto tradeDetails = saved.getDealStructure().tradeInDetails();
        BigDecimal priorPayoff = saved.getDealStructure().tradeInPayoff();
        String lienholderName = tradeDetails != null ? tradeDetails.priorLienholderName() : null;
        String lienholderAcct = tradeDetails != null ? tradeDetails.priorLienholderAccountNumber() : null;

        BigDecimal dealerReserveAmount = BigDecimal.ZERO;
        int recourseDays = 90;
        if (saved.getSnapshot() != null && saved.getSnapshot().dealerReserve() != null) {
            DealerReserveDetails reserve = saved.getSnapshot().dealerReserve();
            dealerReserveAmount = reserve.upfrontReserveDisbursement();
            recourseDays = reserve.subjectToNinetyDayRecourse() ? 90 : 0;
        }

        FundingRequestedPayload payload = new FundingRequestedPayload(
            saved.getId(),
            saved.getDealerId(),
            saved.getCustomerId(),
            saved.getVehicle().vin(),
            saved.getSnapshot().approvedAmount(),
            saved.getDealStructure().requestedLoanAmount(),
            saved.getDealStructure().gapInsuranceAmount(),
            saved.getDealStructure().warrantyAmount(),
            priorPayoff,
            lienholderName,
            lienholderAcct,
            dealerReserveAmount,
            recourseDays,
            saved.getSnapshot().contractApr(),
            saved.getDealStructure().tenorMonths(),
            saved.getContractId(),
            Instant.now());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<FundingRequestedPayload> event = DomainEvent.of(
            ApplicationEvents.FUNDING_REQUEST_EVENT,
            saved.getId(),
            correlationId,
            payload);

        eventPublisher.publish(event);
        log.info("[FUNDING REQUESTED] AppId='{}' -> Transited to FUNDING_PENDING, Reserve='${}'",
            saved.getId(), dealerReserveAmount);

        return mapper.toResponse(saved);
    }

    @Override
    public void recordLoanFunded(String applicationId, String loanId, Instant fundedAt) {
        ApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        doc.setLoanId(loanId);
        doc.setFundedAt(fundedAt);
        doc.setStatus(ApplicationStatus.FUNDED);
        doc.setUpdatedAt(Instant.now());

        repository.save(doc);
        log.info("[LOAN SEALED] AppId='{}', LoanId='{}' -> Status is FUNDED", applicationId, loanId);
    }
}
