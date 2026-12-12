package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationReadyForContractPayload;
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
            Instant.now());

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

}
