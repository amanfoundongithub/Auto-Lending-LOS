package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.SignatureRecord;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.dto.ContractGenerationResponse;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.TilaContractRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.dto.TilaDealDetails;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Service
@Slf4j
public class ApplicationContractServiceImpl implements ApplicationContractService {

    private final EventPublisher            eventPublisher;
    private final ApplicationRepository repository;
    private final ApplicationMapper         mapper;
    private final RestClient docsClient;

    public ApplicationContractServiceImpl(
        EventPublisher eventPublisher,
        ApplicationRepository repository,
        ApplicationMapper mapper,
        @Qualifier("docsClient") RestClient docsClient
    ) {
        this.eventPublisher = eventPublisher;
        this.repository = repository;
        this.mapper = mapper;
        this.docsClient = docsClient;
    }

    @Override
    public void publishReadyForContract(ApplicationDocument doc) {
        ApplicationReadyForContractPayload payload = new ApplicationReadyForContractPayload(
            doc.getId(),
            doc.getDealerId(),
            doc.getCustomerId(),
            doc.getPrimaryApplicant().getFirstName() + " " + doc.getPrimaryApplicant().getLastName(),
            doc.getVehicle().vin(),
            doc.getSnapshot() != null ? doc.getSnapshot().approvedAmount()
                : doc.getDealStructure().requestedLoanAmount(),
            doc.getSnapshot() != null ? doc.getSnapshot().contractApr() : null,
            doc.getDealStructure().tenorMonths(),
            Instant.now(),
            new TilaDealDetails(
                doc.getVehicle().purchasePrice(),
                doc.getDealStructure().downPayment(),
                doc.getDealStructure().tradeInAllowance(),
                doc.getDealStructure().tradeInPayoff(),
                doc.getDealStructure().gapInsuranceAmount(),
                doc.getDealStructure().warrantyAmount(),
                doc.getDealStructure().fees()));

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationReadyForContractPayload> event = DomainEvent.of(
            ApplicationEvents.APPLICATION_READY_FOR_CONTRACT_EVENT,
            doc.getId(),
            correlationId,
            payload);

        eventPublisher.publish(event);
    }

    @Override
    public void generateTilaContractDocument(ApplicationDocument doc) {
        if (doc.getSnapshot() == null || doc.getSnapshot().dealerReserve() == null) return;

        DealerReserveDetails reserve = doc.getSnapshot().dealerReserve();
        var snapshot = doc.getSnapshot();
        var deal = doc.getDealStructure();
        var vehicle = doc.getVehicle();
        TilaContractRequest request = new TilaContractRequest(
            doc.getId(),
            "Premier Dealership Group",
            "100 Auto Mall Parkway, Austin, TX",
            doc.getPrimaryApplicant().getFirstName() + " " + doc.getPrimaryApplicant().getLastName(),
            doc.getCoApplicant() == null ? null : doc.getCoApplicant().firstName() + " " + doc.getCoApplicant().lastName(),
            "123 Main Street, Austin, TX",
            vehicle.vin(),
            vehicle.year() + " " + vehicle.make() + " " + vehicle.model() + " " + vehicle.trim(),
            vehicle.mileage(),
            reserve.contractApr(),
            reserve.totalInterestSpread(),
            snapshot.approvedAmount(),
            reserve.contractMonthlyPayment().multiply(BigDecimal.valueOf(deal.tenorMonths())),
            deal.tenorMonths(),
            reserve.contractMonthlyPayment(),
            LocalDate.now().plusMonths(1).withDayOfMonth(1),
            vehicle.purchasePrice(),
            deal.downPayment() == null ? BigDecimal.ZERO : deal.downPayment(),
            (deal.tradeInAllowance() == null ? BigDecimal.ZERO : deal.tradeInAllowance())
                .subtract(deal.tradeInPayoff() == null ? BigDecimal.ZERO : deal.tradeInPayoff()),
            deal.gapInsuranceAmount(),
            deal.warrantyAmount(),
            doc.getPrimarySignatureRecord() == null ? null : doc.getPrimarySignatureRecord().signedBy(),
            doc.getPrimarySignatureRecord() == null ? null : doc.getPrimarySignatureRecord().signedAt().toString(),
            doc.getPrimarySignatureRecord() == null ? null : doc.getPrimarySignatureRecord().ipAddress(),
            doc.getCoApplicantSignatureRecord() == null ? null : doc.getCoApplicantSignatureRecord().signedBy(),
            doc.getCoApplicantSignatureRecord() == null ? null : doc.getCoApplicantSignatureRecord().signedAt().toString(),
            doc.getCoApplicantSignatureRecord() == null ? null : doc.getCoApplicantSignatureRecord().ipAddress(),
            new TilaDealDetails(vehicle.purchasePrice(), deal.downPayment(), deal.tradeInAllowance(),
                deal.tradeInPayoff(), deal.gapInsuranceAmount(), deal.warrantyAmount(), deal.fees()));

        ContractGenerationResponse response = docsClient.post()
            .uri("/api/v1/documents/contracts/generate")
            .body(request)
            .retrieve()
            .body(ContractGenerationResponse.class);
        if (response != null) {
            doc.setContractDocumentId(response.documentId());
            repository.save(doc);
            log.info("[CONTRACT PDF LINKED] AppId='{}', DocumentId='{}'", doc.getId(), response.documentId());
        }
    }

    @Override
    public void recordContractGenerated(String applicationId, String contractId, String contractDocumentId) {

        ApplicationDocument doc = repository.findById(applicationId)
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
    public ApplicationResponse signContract(String applicationId, String signerRole, String signerName, String ipAddress) {

        ApplicationDocument doc = repository.findById(applicationId)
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
        return mapper.toResponse(repository.save(doc));
    }

}
