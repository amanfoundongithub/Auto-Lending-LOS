package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.SignatureRecord;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.IncomeVerificationCalculator;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.dto.CapacityRecalculationRequest;
import com.autolos.contracts.dto.CapacityRecalculationResponse;
import com.autolos.contracts.dto.ContractGenerationResponse;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.IncomeVerificationResult;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.dto.PaystubVerificationRequest;
import com.autolos.contracts.dto.PolicyOverrideRecord;
import com.autolos.contracts.dto.TilaContractRequest;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.TradeInDetailsDto;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FundingRequestedPayload;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class LoanApplicationServiceImpl implements LoanApplicationService {

    private static final Logger log = LoggerFactory.getLogger(LoanApplicationServiceImpl.class);

    private final EventPublisher eventPublisher;
    private final LoanApplicationRepository repository;
    private final RestClient decisionClient;
    private final RestClient docsClient;
    private final IncomeVerificationCalculator incomeCalculator;

    public record RateRefreshRequest(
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

    public LoanApplicationServiceImpl(
            EventPublisher eventPublisher,
            LoanApplicationRepository repository,
        @Qualifier("decisionClient") RestClient decisionClient,
        @Qualifier("docsClient") RestClient docsClient,
            IncomeVerificationCalculator incomeCalculator) {
        this.eventPublisher = eventPublisher;
        this.repository = repository;
        this.decisionClient = decisionClient;
        this.docsClient = docsClient;
        this.incomeCalculator = incomeCalculator;
    }

    @Override
    public ApplicationResponse createDraft(CreateApplicationRequest request) {
        String appId = "APP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String customerId = (request.primaryApplicant() != null && request.primaryApplicant().customerId() != null)
                ? request.primaryApplicant().customerId()
                : "CUST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        LoanApplicationDocument doc = new LoanApplicationDocument(
                appId,
                request.dealerId(),
                customerId,
                ApplicationStatus.DRAFT,
                request.primaryApplicant(),
                request.coApplicant(),
                request.vehicle(),
                request.dealStructure(),
                null,
                Instant.now(),
                Instant.now());
        doc.setApplicationExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));
        LoanApplicationDocument saved = repository.save(doc);
        return toResponse(saved);
    }

    @Override
    public ApplicationResponse submit(String applicationId) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT applications can be submitted. Current: " + doc.getStatus());
        }

        doc.setStatus(ApplicationStatus.SUBMITTED);
        doc.setUpdatedAt(Instant.now());
        LoanApplicationDocument saved = repository.save(doc);

        ApplicationSubmittedPayload payload = new ApplicationSubmittedPayload(
                saved.getId(),
                saved.getDealerId(),
                saved.getCustomerId(),
                saved.getPrimaryApplicant(),
                saved.getCoApplicant(),
                saved.getVehicle(),
                saved.getDealStructure());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationSubmittedPayload> event = DomainEvent.of(
                "APPLICATION_SUBMITTED",
                saved.getId(),
                correlationId,
                payload);

        eventPublisher.publish(event);
        return toResponse(saved);
    }

    @Override
    public Optional<ApplicationResponse> getById(String applicationId) {
        return repository.findById(applicationId).map(this::toResponse);
    }

    @Override
    public void updateDecision(String applicationId, DecisionRenderedPayload payload) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.SUBMITTED && doc.getStatus() != ApplicationStatus.IN_REVIEW) {
            throw new IllegalStateException(
                    "Application must be in SUBMITTED/IN_REVIEW state before applying a decision. Current: "
                            + doc.getStatus());
        }

        UnderwritingSnapshot snapshot = new UnderwritingSnapshot(
                payload.decisionStatus() != null ? payload.decisionStatus().name() : null,
                payload.creditTier() != null ? payload.creditTier().name() : null,
                payload.creditScore(),
                payload.primaryCreditScore(),
                payload.coApplicantCreditScore(),
                payload.approvedAmount(),
                payload.buyRate(),
                payload.contractApr(),
                payload.ltvRatio(),
                payload.dtiRatio(),
                payload.ptiRatio(),
                payload.requiredStipulations(),
                payload.adverseActionReasons(),
                payload.counterOffer(),
                payload.dealerReserve(),
                payload.complianceCheckResult(),
                Instant.now());

        doc.setSnapshot(snapshot);
        doc.setRateLockExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));

        if (payload.decisionStatus() == ApplicationStatus.DECIDED_COUNTER_OFFER) {
            doc.setStatus(ApplicationStatus.DECIDED_COUNTER_OFFER);
            doc.setActiveCounterOffer(payload.counterOffer());
            log.info("[COUNTER OFFER ISSUED] AppId='{}', CounterLoan='${}', AdditionalDown='${}'",
                    applicationId, payload.counterOffer().counterLoanAmount(),
                    payload.counterOffer().additionalDownPaymentRequired());
        } else if (payload.decisionStatus() == ApplicationStatus.DECIDED_APPROVED) {
            if (payload.requiredStipulations() != null && !payload.requiredStipulations().isEmpty()) {
                List<StipulationItem> items = payload.requiredStipulations().stream()
                        .map(StipulationItem::new)
                        .toList();
                doc.setStipulations(new ArrayList<>(items));
                doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
            } else {
                doc.setStipulations(new ArrayList<>());
                doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
                publishReadyForContract(doc);
            }
        } else {
            doc.setStatus(payload.decisionStatus());
        }
        doc.setUpdatedAt(Instant.now());
        repository.save(doc);
    }

    @Override
    public void attachUploadedDocument(String applicationId, String documentType, String documentId) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        boolean matched = false;
        if (doc.getStipulations() != null) {
            for (StipulationItem item : doc.getStipulations()) {
                if (item.getStipulationCode().equalsIgnoreCase(documentType)) {
                    item.attachDocument(documentId);
                    matched = true;
                    log.info("[STIP ATTACHED] AppId='{}', Stip='{}', DocId='{}'", applicationId, documentType,
                            documentId);
                    break;
                }
            }
        }

        if (!matched) {
            log.warn("[STIP UNMATCHED] Received DocId='{}' for AppId='{}' with Type='{}' but no matching stip found",
                    documentId, applicationId, documentType);
        }

        doc.setUpdatedAt(Instant.now());
        repository.save(doc);
    }

    @Override
    public ApplicationResponse verifyStipulation(String applicationId, String stipCode, String underwriterId) {
        return processStipulationReview(applicationId, stipCode, underwriterId, true);
    }

    @Override
    public ApplicationResponse waiveStipulation(String applicationId, String stipCode, String underwriterId) {
        return processStipulationReview(applicationId, stipCode, underwriterId, false);
    }

    private ApplicationResponse processStipulationReview(
            String applicationId,
            String stipCode,
            String underwriterId,
            boolean isVerify) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStipulations() != null) {
            doc.getStipulations().stream()
                    .filter(s -> s.getStipulationCode().equalsIgnoreCase(stipCode))
                    .findFirst()
                    .ifPresent(s -> {
                        if (isVerify) {
                            s.verify(underwriterId);
                            log.info("[STIP VERIFIED] AppId='{}', Stip='{}', By='{}'", applicationId, stipCode,
                                    underwriterId);
                        } else {
                            s.waive(underwriterId);
                            log.info("[STIP WAIVED] AppId='{}', Stip='{}', By='{}'", applicationId, stipCode,
                                    underwriterId);
                        }
                    });
        }

        if (doc.areAllStipulationsCleared() && doc.getStatus() == ApplicationStatus.STIPULATIONS_PENDING) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            log.info("[ALL STIPS CLEARED] Transitioning AppId='{}' to STIPULATIONS_CLEARED", applicationId);
            publishReadyForContract(doc);
        }

        doc.setUpdatedAt(Instant.now());
        return toResponse(repository.save(doc));
    }

    private void publishReadyForContract(LoanApplicationDocument doc) {
        ApplicationReadyForContractPayload payload = new ApplicationReadyForContractPayload(
                doc.getId(),
                doc.getDealerId(),
                doc.getCustomerId(),
                doc.getPrimaryApplicant().firstName() + " " + doc.getPrimaryApplicant().lastName(),
                doc.getVehicle().vin(),
                doc.getSnapshot() != null ? doc.getSnapshot().approvedAmount()
                        : doc.getDealStructure().requestedLoanAmount(),
                doc.getSnapshot() != null ? doc.getSnapshot().contractApr() : null,
                doc.getDealStructure().tenorMonths(),
                Instant.now());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationReadyForContractPayload> event = DomainEvent.of(
                "APPLICATION_READY_FOR_CONTRACT",
                doc.getId(),
                correlationId,
                payload);

        eventPublisher.publish(event);
    }

    @Override
    public void recordContractGenerated(String applicationId, String contractId, String contractDocumentId) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        doc.setContractId(contractId);
        doc.setContractDocumentId(contractDocumentId);
        doc.setStatus(ApplicationStatus.CONTRACT_GENERATED);
        doc.setUpdatedAt(Instant.now());

        log.info("[CONTRACT ATTACHED] AppId='{}', ContractId='{}', DocId='{}' -> Transited to CONTRACT_GENERATED",
                applicationId, contractId, contractDocumentId);

        repository.save(doc);
    }

    @Override
    public ApplicationResponse signContract(String applicationId, String signerRole, String signerName,
            String ipAddress) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.CONTRACT_GENERATED
                && doc.getStatus() != ApplicationStatus.PARTIALLY_SIGNED) {
            throw new IllegalStateException(
                    "Only CONTRACT_GENERATED or PARTIALLY_SIGNED applications can be signed. Current: "
                            + doc.getStatus());
        }

        String role = (signerRole != null && !signerRole.isBlank()) ? signerRole.toUpperCase() : "PRIMARY";
        String effectiveIp = (ipAddress != null && !ipAddress.isBlank()) ? ipAddress : "127.0.0.1";

        SignatureRecord sig = new SignatureRecord(
                role,
                signerName,
                effectiveIp,
                "CLICK_TO_SIGN_DOCUSIGN_SIM",
                Instant.now());

        if ("CO_APPLICANT".equals(role)) {
            if (!doc.hasCoApplicant()) {
                throw new IllegalArgumentException("Cannot sign as CO_APPLICANT on an individual application");
            }
            doc.setCoApplicantSignatureRecord(sig);
            log.info("[CO-APPLICANT SIGNED] AppId='{}', Signer='{}'", applicationId, signerName);
        } else {
            doc.setPrimarySignatureRecord(sig);
            log.info("[PRIMARY SIGNED] AppId='{}', Signer='{}'", applicationId, signerName);
        }

        if (doc.isFullySigned()) {
            doc.setStatus(ApplicationStatus.CONTRACT_SIGNED);
            log.info("[ALL PARTIES SIGNED] AppId='{}' -> Status is CONTRACT_SIGNED", applicationId);
        } else {
            doc.setStatus(ApplicationStatus.PARTIALLY_SIGNED);
            log.info("[PARTIAL SIGNATURE] AppId='{}' -> Status is PARTIALLY_SIGNED", applicationId);
        }

        doc.setUpdatedAt(Instant.now());
        return toResponse(repository.save(doc));
    }

    @Override
    public ApplicationResponse requestFunding(String applicationId) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.CONTRACT_SIGNED) {
            throw new IllegalStateException(
                    "Application must be in CONTRACT_SIGNED state to request funding. Current: " + doc.getStatus());
        }

        doc.setStatus(ApplicationStatus.FUNDING_PENDING);
        doc.setUpdatedAt(Instant.now());
        LoanApplicationDocument saved = repository.save(doc);

        TradeInDetailsDto tradeDetails = saved.getDealStructure().tradeInDetails();
        BigDecimal priorPayoff = saved.getDealStructure().tradeInPayoff();
        String lienholderName = tradeDetails != null ? tradeDetails.priorLienholderName() : null;
        String lienholderAcct = tradeDetails != null ? tradeDetails.priorLienholderAccountNumber() : null;

        BigDecimal dealerReserveAmount = BigDecimal.ZERO;
        Integer recourseDays = 90;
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
                "FUNDING_REQUESTED",
                saved.getId(),
                correlationId,
                payload);

        eventPublisher.publish(event);
        log.info("[FUNDING REQUESTED] AppId='{}' -> Transited to FUNDING_PENDING, Reserve='${}'",
                saved.getId(), dealerReserveAmount);

        return toResponse(saved);
    }

    @Override
    public void recordLoanFunded(String applicationId, String loanId, Instant fundedAt) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        doc.setLoanId(loanId);
        doc.setFundedAt(fundedAt);
        doc.setStatus(ApplicationStatus.FUNDED);
        doc.setUpdatedAt(Instant.now());

        repository.save(doc);
        log.info("[LOAN SEALED] AppId='{}', LoanId='{}' -> Status is FUNDED", applicationId, loanId);
    }

    @Override
    public ApplicationResponse acceptCounterOffer(String applicationId, String acceptedBy) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.DECIDED_COUNTER_OFFER) {
            throw new IllegalStateException(
                    "Only DECIDED_COUNTER_OFFER applications can be accepted. Current: " + doc.getStatus());
        }

        CounterOfferDetails counter = doc.getActiveCounterOffer();
        if (counter == null) {
            throw new IllegalStateException("No active counter offer found for application: " + applicationId);
        }

        DealStructureDto original = doc.getDealStructure();
        DealStructureDto restructured = new DealStructureDto(
                counter.counterLoanAmount(),
                counter.requiredTotalDownPayment(),
                original.tradeInAllowance(),
                original.tradeInPayoff(),
                counter.proposedTenorMonths() != null ? counter.proposedTenorMonths() : original.tenorMonths(),
                original.gapInsuranceAmount(),
                original.warrantyAmount(),
                original.dealerMarkupRate());

        doc.setDealStructure(restructured);

        List<StipulationItem> stips = doc.getStipulations() != null ? new ArrayList<>(doc.getStipulations())
                : new ArrayList<>();
        if (doc.getSnapshot() != null && doc.getSnapshot().requiredStipulations() != null) {
            for (String code : doc.getSnapshot().requiredStipulations()) {
                boolean exists = stips.stream().anyMatch(s -> s.getStipulationCode().equalsIgnoreCase(code));
                if (!exists) {
                    stips.add(new StipulationItem(code));
                }
            }
        }
        doc.setStipulations(stips);

        if (doc.areAllStipulationsCleared()) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            publishReadyForContract(doc);
        } else {
            doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
        }

        doc.setUpdatedAt(Instant.now());
        log.info(
                "[COUNTER OFFER ACCEPTED] AppId='{}' by '{}', Deal restructured to LoanAmount='${}', DownPayment='${}'",
                applicationId, acceptedBy, restructured.requestedLoanAmount(), restructured.downPayment());

        return toResponse(repository.save(doc));
    }

    @Override
    public ApplicationResponse rejectCounterOffer(String applicationId, String reason) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.DECIDED_COUNTER_OFFER) {
            throw new IllegalStateException(
                    "Only DECIDED_COUNTER_OFFER applications can be rejected. Current: " + doc.getStatus());
        }

        doc.setStatus(ApplicationStatus.DECIDED_DECLINED);
        doc.setUpdatedAt(Instant.now());
        log.info("[COUNTER OFFER REJECTED] AppId='{}', Reason='{}' -> Transited to DECIDED_DECLINED", applicationId,
                reason);

        return toResponse(repository.save(doc));
    }

    @Override
    public ApplicationResponse reRateApplication(String applicationId) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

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
                Instant.now());

        doc.setSnapshot(updatedSnapshot);
        doc.setRateLockExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));

        if (doc.areAllStipulationsCleared()) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            publishReadyForContract(doc);
        } else {
            doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
        }

        doc.setUpdatedAt(Instant.now());
        LoanApplicationDocument saved = repository.save(doc);

        log.info("[RATE RE-LOCKED] AppId='{}' -> New BuyRate='{}%', ContractApr='{}%', NewLockExpiry='{}'",
                applicationId, freshRates.buyRate(), freshRates.contractApr(), saved.getRateLockExpiresAt());

        return toResponse(saved);
    }

    // Inside LoanApplicationServiceImpl.java:

    @Override
    public List<ApplicationResponse> getManualReviewQueue() {
        return repository.findByStatus(ApplicationStatus.PENDING_MANUAL_REVIEW)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ApplicationResponse applyUnderwriterDecision(String applicationId,
            ManualUnderwritingDecisionRequest request) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.PENDING_MANUAL_REVIEW) {
            throw new IllegalStateException(
                    "Only applications in PENDING_MANUAL_REVIEW can receive underwriter overrides. Current: "
                            + doc.getStatus());
        }

        if ("DECLINE".equalsIgnoreCase(request.action())) {
            doc.setStatus(ApplicationStatus.DECIDED_DECLINED);
            doc.setUpdatedAt(Instant.now());

            // Emit DECISION_RENDERED with DECLINED status to trigger Adverse Action Notice
            // pipeline
            DecisionRenderedPayload declinedPayload = new DecisionRenderedPayload(
                    doc.getId(),
                    ApplicationStatus.DECIDED_DECLINED,
                    doc.getSnapshot() != null ? CreditTier.valueOf(doc.getSnapshot().creditTier())
                            : CreditTier.SUBPRIME,
                    doc.getSnapshot() != null ? doc.getSnapshot().creditScore() : 600,
                    doc.getSnapshot() != null ? doc.getSnapshot().primaryCreditScore() : 600,
                    doc.getSnapshot() != null ? doc.getSnapshot().coApplicantCreditScore() : null,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    doc.getSnapshot() != null ? doc.getSnapshot().ltvRatio() : BigDecimal.ZERO,
                    doc.getSnapshot() != null ? doc.getSnapshot().dtiRatio() : BigDecimal.ZERO,
                    doc.getSnapshot() != null ? doc.getSnapshot().ptiRatio() : BigDecimal.ZERO,
                    List.of(),
                    request.adverseReasonsIfDeclined() != null ? request.adverseReasonsIfDeclined()
                            : List.of("MANUAL_UNDERWRITER_DECLINE"),
                    null,
                    null,
                    Instant.now());

            eventPublisher.publish(DomainEvent.of("DECISION_RENDERED", doc.getId(),
                    MDC.get(CorrelationIdFilter.MDC_KEY), declinedPayload));
            return toResponse(repository.save(doc));
        }

        // Action: APPROVE_WITH_EXCEPTION
        BigDecimal approvedAmt = request.approvedAmountOverride() != null
                ? request.approvedAmountOverride()
                : doc.getDealStructure().requestedLoanAmount();

        // Call decision-service /rate-refresh with discretionary discount applied
        BigDecimal discountBps = request.discretionaryRateDiscountBps() != null ? request.discretionaryRateDiscountBps()
                : BigDecimal.ZERO;

        // Calculate new buy rate after discount
        CreditTier tier = CreditTier.valueOf(doc.getSnapshot().creditTier());
        BigDecimal baseBuyRate = switch (tier) {
            case SUPER_PRIME -> BigDecimal.valueOf(5.49);
            case PRIME -> BigDecimal.valueOf(6.99);
            case NEAR_PRIME -> BigDecimal.valueOf(9.49);
            default -> BigDecimal.valueOf(13.99);
        };
        BigDecimal discountedBuyRate = baseBuyRate.subtract(discountBps).max(BigDecimal.valueOf(2.00));
        BigDecimal contractApr = discountedBuyRate.add(
                doc.getDealStructure().dealerMarkupRate() != null
                        ? doc.getDealStructure().dealerMarkupRate().min(BigDecimal.valueOf(2.00))
                        : BigDecimal.ZERO);

        // Record Audit Trail
        PolicyOverrideRecord audit = new PolicyOverrideRecord(
                request.underwriterId(),
                request.underwriterRole() != null ? request.underwriterRole() : "SENIOR_UNDERWRITER",
                request.overrideType() != null ? request.overrideType() : "CAPACITY_EXCEPTION",
                doc.getSnapshot().approvedAmount(),
                approvedAmt,
                discountBps,
                request.reasonCode() != null ? request.reasonCode() : "STRONG_COMPENSATING_FACTORS",
                request.justificationNotes(),
                request.compensatingFactors(),
                Instant.now());

        List<PolicyOverrideRecord> overrides = doc.getUnderwriterOverrides() != null ? doc.getUnderwriterOverrides()
                : new ArrayList<>();
        overrides.add(audit);
        doc.setUnderwriterOverrides(overrides);

        // Inject Custom Stipulations
        List<StipulationItem> stips = doc.getStipulations() != null ? doc.getStipulations() : new ArrayList<>();
        if (request.customStipulationsToAdd() != null) {
            for (String c : request.customStipulationsToAdd()) {
                if (stips.stream().noneMatch(s -> s.getStipulationCode().equalsIgnoreCase(c))) {
                    stips.add(new StipulationItem(c));
                }
            }
        }
        doc.setStipulations(stips);

        // Update snapshot with approved status and renewed rate lock
        UnderwritingSnapshot old = doc.getSnapshot();
        UnderwritingSnapshot refreshedSnap = new UnderwritingSnapshot(
                ApplicationStatus.DECIDED_APPROVED.name(),
                old.creditTier(),
                old.creditScore(),
                old.primaryCreditScore(),
                old.coApplicantCreditScore(),
                approvedAmt,
                discountedBuyRate,
                contractApr,
                old.ltvRatio(),
                old.dtiRatio(),
                old.ptiRatio(),
                stips.stream().map(StipulationItem::getStipulationCode).toList(),
                List.of(),
                null,
                old.dealerReserve(),
                Instant.now());

        doc.setSnapshot(refreshedSnap);
        doc.setRateLockExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));

        if (doc.areAllStipulationsCleared()) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            publishReadyForContract(doc);
        } else {
            doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
        }

        doc.setUpdatedAt(Instant.now());
        log.info("[MANUAL OVERRIDE APPROVED] AppId='{}' by '{}' ({}), Discount='-{} bps', Status='{}'",
                applicationId, request.underwriterId(), request.reasonCode(), discountBps, doc.getStatus());

        return toResponse(repository.save(doc));
    }

    @Override
public ApplicationResponse verifyPaystubIncome(String applicationId, PaystubVerificationRequest request) {
    LoanApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

    BigDecimal statedMonthly = doc.getPrimaryApplicant().monthlyGrossIncome();
    if ("CO_APPLICANT".equalsIgnoreCase(request.applicantType()) && doc.getCoApplicant() != null) {
        statedMonthly = doc.getCoApplicant().monthlyGrossIncome();
    }

    // 1. Run Paystub Normalization & Variance Math
    IncomeVerificationResult result = incomeCalculator.calculate(statedMonthly, request);
    doc.setIncomeVerificationResult(result);

    // 2. Locate or initialize the stipulation in-memory
    String stipCode = "PROOF_OF_INCOME_RECENT_PAYSTUB";
    List<StipulationItem> stips = doc.getStipulations() != null 
            ? doc.getStipulations() 
            : new ArrayList<>();

    StipulationItem incomeStip = stips.stream()
            .filter(item -> item.getStipulationCode().equalsIgnoreCase(stipCode))
            .findFirst()
            .orElse(null);

    // If testing on prime deals where this stip wasn't auto-generated, add it
    if (incomeStip == null) {
        incomeStip = new StipulationItem(stipCode);
        stips.add(incomeStip);
        doc.setStipulations(stips);
    }

    // Attach document in-memory (DO NOT call attachUploadedDocument() to avoid optimistic lock conflict)
    if (request.documentId() != null && !request.documentId().isBlank()) {
        incomeStip.attachDocument(request.documentId());
    }

    // 3. Evaluate Variance
    if (!result.toleranceExceeded()) {
        // CASE A: Within 10% tolerance -> Clear stipulation
        incomeStip.verify("AUTO_INCOME_CALCULATOR");
        log.info("[INCOME VERIFIED] AppId='{}', Stated='${}', Verified='${}', Variance='{}%' -> Stipulation CLEARED",
                applicationId, statedMonthly, result.verifiedMonthlyIncome(), result.variancePercentage());

        if (doc.areAllStipulationsCleared() && doc.getStatus() == ApplicationStatus.STIPULATIONS_PENDING) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            publishReadyForContract(doc);
        }
    } else {
        // CASE B: Variance > 10% -> Re-calculate capacity
        log.warn("[INCOME VARIANCE EXCEEDED] AppId='{}', Stated='${}', Verified='${}', Shortfall='{}%' -> Recalculating Capacity",
                applicationId, statedMonthly, result.verifiedMonthlyIncome(), result.variancePercentage());

        BigDecimal revisedHouseholdGross = result.verifiedMonthlyIncome();
        if (doc.hasCoApplicant() && !"CO_APPLICANT".equalsIgnoreCase(request.applicantType())) {
            BigDecimal coIncome = doc.getCoApplicant().monthlyGrossIncome() != null 
                    ? doc.getCoApplicant().monthlyGrossIncome() 
                    : BigDecimal.ZERO;
            revisedHouseholdGross = revisedHouseholdGross.add(coIncome);
        }

        BigDecimal housing = doc.getPrimaryApplicant().monthlyHousingExpense();
        BigDecimal contractPmt = (doc.getSnapshot() != null && doc.getSnapshot().dealerReserve() != null)
                ? doc.getSnapshot().dealerReserve().contractMonthlyPayment()
                : BigDecimal.ZERO;

        CapacityRecalculationRequest capReq = new CapacityRecalculationRequest(
                revisedHouseholdGross,
                housing,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                contractPmt
        );

        CapacityRecalculationResponse capResp = decisionClient.post()
                .uri("/api/v1/decisions/recalculate-capacity")
                .body(capReq)
                .retrieve()
                .body(CapacityRecalculationResponse.class);

        if (capResp != null) {
            UnderwritingSnapshot old = doc.getSnapshot();
            UnderwritingSnapshot updated = new UnderwritingSnapshot(
                    old.decisionStatus(),
                    old.creditTier(),
                    old.creditScore(),
                    old.primaryCreditScore(),
                    old.coApplicantCreditScore(),
                    old.approvedAmount(),
                    old.buyRate(),
                    old.contractApr(),
                    old.ltvRatio(),
                    capResp.revisedDti(),
                    capResp.revisedPti(),
                    old.requiredStipulations(),
                    List.of("INCOME_VARIANCE_SHORTFALL: Stated $" + statedMonthly + " vs Verified $" 
                            + result.verifiedMonthlyIncome() + " (Variance: " + result.variancePercentage() + "%)"),
                    old.counterOffer(),
                    old.dealerReserve(),
                    Instant.now()
            );
            doc.setSnapshot(updated);

            if (capResp.borderlineDtiExceeded() || capResp.hardDtiExceeded()) {
                doc.setStatus(ApplicationStatus.PENDING_MANUAL_REVIEW);
                log.warn("[AUTO-ROUTED MANUAL REVIEW] AppId='{}' -> New DTI='{}%' breaches tolerance, transited to PENDING_MANUAL_REVIEW",
                        applicationId, capResp.revisedDti());
            }
        }
    }

    doc.setUpdatedAt(Instant.now());
    return toResponse(repository.save(doc));
}

// Method inside LoanApplicationServiceImpl:
public void generateTilaContractDocument(LoanApplicationDocument doc) {
    if (doc.getSnapshot() == null || doc.getSnapshot().dealerReserve() == null) {
        return;
    }

    DealerReserveDetails reserve = doc.getSnapshot().dealerReserve();
    UnderwritingSnapshot snap = doc.getSnapshot();

    TilaContractRequest req = new TilaContractRequest(
            doc.getId(),
            "Premier Dealership Group",
            "100 Auto Mall Parkway, Austin, TX",
            doc.getPrimaryApplicant().firstName() + " " + doc.getPrimaryApplicant().lastName(),
            doc.hasCoApplicant() ? doc.getCoApplicant().firstName() + " " + doc.getCoApplicant().lastName() : null,
            "123 Main Street, Austin, TX",
            doc.getVehicle().vin(),
            doc.getVehicle().year() + " " + doc.getVehicle().make() + " " + doc.getVehicle().model() + " " + doc.getVehicle().trim(),
            doc.getVehicle().mileage(),
            reserve.contractApr(),
            reserve.totalInterestSpread(), // Finance charge
            snap.approvedAmount(),
            reserve.contractMonthlyPayment().multiply(BigDecimal.valueOf(doc.getDealStructure().tenorMonths())),
            doc.getDealStructure().tenorMonths(),
            reserve.contractMonthlyPayment(),
            LocalDate.now().plusMonths(1).withDayOfMonth(1),
            doc.getVehicle().purchasePrice(),
            doc.getDealStructure().downPayment() != null ? doc.getDealStructure().downPayment() : BigDecimal.ZERO,
            doc.getDealStructure().tradeInAllowance() != null ? doc.getDealStructure().tradeInAllowance() : BigDecimal.ZERO,
            doc.getDealStructure().gapInsuranceAmount(),
            doc.getDealStructure().warrantyAmount(),
            doc.getPrimarySignatureRecord() != null ? doc.getPrimarySignatureRecord().signedBy() : null,
            doc.getPrimarySignatureRecord() != null ? doc.getPrimarySignatureRecord().signedAt().toString() : null,
            doc.getPrimarySignatureRecord() != null ? doc.getPrimarySignatureRecord().ipAddress() : null,
            doc.getCoApplicantSignatureRecord() != null ? doc.getCoApplicantSignatureRecord().signedBy() : null,
            doc.getCoApplicantSignatureRecord() != null ? doc.getCoApplicantSignatureRecord().signedAt().toString() : null,
            doc.getCoApplicantSignatureRecord() != null ? doc.getCoApplicantSignatureRecord().ipAddress() : null
    );

    ContractGenerationResponse resp = docsClient.post()
            .uri("/api/v1/documents/contracts/generate")
            .body(req)
            .retrieve()
            .body(ContractGenerationResponse.class);

    if (resp != null) {
        doc.setContractDocumentId(resp.documentId());
        log.info("[CONTRACT PDF LINKED] AppId='{}', DocumentId='{}'", doc.getId(), resp.documentId());
    }
}

    private ApplicationResponse toResponse(LoanApplicationDocument doc) {
        return new ApplicationResponse(
                doc.getId(),
                doc.getDealerId(),
                doc.getCustomerId(),
                doc.getStatus(),
                doc.getPrimaryApplicant(),
                doc.getCoApplicant(),
                doc.getVehicle(),
                doc.getDealStructure(),
                doc.getSnapshot(),
                doc.getStipulations(),
                doc.getActiveCounterOffer(),
                doc.getAdverseActionNoticeId(),
                doc.getAdverseActionGeneratedAt(),
                doc.getContractId(),
                doc.getContractDocumentId(),
                doc.getPrimarySignatureRecord(),
                doc.getCoApplicantSignatureRecord(),
                doc.getRateLockExpiresAt(),
                doc.getApplicationExpiresAt(),
                doc.getUnderwriterOverrides(),
                doc.getIncomeVerificationResult(),
                doc.getLoanId(),
                doc.getFundedAt(),
                doc.getCreatedAt(),
                doc.getUpdatedAt());
    }
}