package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.SignatureRecord;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.dto.TilaDealDetails;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationContractServiceImpl implements ApplicationContractService {

    private final EventPublisher            eventPublisher;
    private final LoanApplicationRepository repository;
    private final ApplicationMapper         mapper;

    @Override
    public void publishReadyForContract(LoanApplicationDocument doc) {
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
    public ApplicationResponse signContract(String applicationId, String signerRole, String signerName, String ipAddress) {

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
        return mapper.toResponse(repository.save(doc));
    }

}
