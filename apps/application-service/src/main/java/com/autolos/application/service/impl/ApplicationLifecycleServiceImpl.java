package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationLifecycleService;
import com.autolos.application.service.FraudHoldGuard;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.ApplicationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
public class ApplicationLifecycleServiceImpl implements ApplicationLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationLifecycleServiceImpl.class);

    private final ApplicationRepository  repository;
    private final ApplicationMapper          mapper;
    private final RestClient                 decisionClient;
    private final ApplicationContractService contractService;


    public ApplicationLifecycleServiceImpl(
        ApplicationRepository repository,
        ApplicationMapper mapper,
        ApplicationContractService contractService,
        @Qualifier("decisionClient") RestClient decisionClient
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.contractService = contractService;
        this.decisionClient = decisionClient;
    }

    @Override
    public Optional<ApplicationResponse> getById(String applicationId) {
        return repository.findById(applicationId).map(this::toRes);
    }

    @Override
    public ApplicationResponse reRateApplication(String applicationId) {
        ApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        FraudHoldGuard.requireNoHold(doc);
        if (doc.getStatus() != ApplicationStatus.RATE_EXPIRED) {
            throw new IllegalStateException(
                "Only RATE_EXPIRED applications can be re-rated. Current: " + doc.getStatus());
        }

        if (doc.getSnapshot() == null || doc.getSnapshot().creditTier() == null) {
            throw new IllegalStateException(
                "Cannot re-rate application without prior decision snapshot: " + applicationId);
        }

        BigDecimal totalFinanced = doc.getSnapshot().approvedAmount() != null
            ? doc.getSnapshot().approvedAmount()
            : doc.getDealStructure().requestedLoanAmount();

        RateRefreshRequest refreshReq = new RateRefreshRequest(
            applicationId,
            doc.getSnapshot().creditTier(),
            doc.getDealStructure().tenorMonths(),
            totalFinanced,
            doc.getDealStructure().dealerMarkupRate());

        RateRefreshResponse freshRates = decisionClient.post()
            .uri("/api/v1/decisions/rate-refresh")
            .body(refreshReq)
            .retrieve()
            .body(RateRefreshResponse.class);

        if (freshRates == null) {
            throw new IllegalStateException("Received empty response from decision-service rate-refresh");
        }

        UnderwritingSnapshot oldSnap = doc.getSnapshot();
        UnderwritingSnapshot updatedSnapshot = new UnderwritingSnapshot(
            oldSnap.decisionStatus(),
            oldSnap.creditTier(),
            oldSnap.creditScore(),
            oldSnap.primaryCreditScore(),
            oldSnap.coApplicantCreditScore(),
            oldSnap.approvedAmount(),
            freshRates.buyRate(),
            freshRates.contractApr(),
            oldSnap.ltvRatio(),
            oldSnap.dtiRatio(),
            oldSnap.ptiRatio(),
            oldSnap.requiredStipulations(),
            oldSnap.adverseActionReasons(),
            oldSnap.counterOffer(),
            freshRates.dealerReserve(),
            oldSnap.complianceCheckResult(),
            Instant.now(),
            oldSnap.evaluatedScenarioId(),
            oldSnap.coApplicantCreditScores(),
            oldSnap.coApplicantCreditScoreDetails());

        doc.setSnapshot(updatedSnapshot);
        doc.setRateLockExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));

        if (doc.areAllStipulationsCleared()) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            contractService.publishReadyForContract(doc);
        } else {
            doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
        }

        doc.setUpdatedAt(Instant.now());
        ApplicationDocument saved = repository.save(doc);

        log.info("[RATE RE-LOCKED] AppId='{}' -> New BuyRate='{}%', ContractApr='{}%', NewLockExpiry='{}'",
            applicationId, freshRates.buyRate(), freshRates.contractApr(), saved.getRateLockExpiresAt());

        return mapper.toResponse(saved);
    }

    public record RateRefreshRequest(
        String applicationId,
        String creditTier,
        int tenorMonths,
        BigDecimal totalFinanced,
        BigDecimal dealerMarkupRate) {
    }

    public record RateRefreshResponse(
        BigDecimal buyRate,
        BigDecimal contractApr,
        DealerReserveDetails dealerReserve) {
    }

    private ApplicationResponse toRes(ApplicationDocument doc) {
        return mapper.toResponse(doc);
    }

}
