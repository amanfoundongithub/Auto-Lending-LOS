package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.SignatureRecord;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.dto.TilaContractRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.dto.TilaDealDetails;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.stream.Collectors;

@Service
public class ApplicationContractServiceImpl implements ApplicationContractService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationContractServiceImpl.class);

    private final EventPublisher            eventPublisher;
    private final ApplicationRepository repository;
    private final ApplicationMapper         mapper;

    public ApplicationContractServiceImpl(
        EventPublisher eventPublisher,
        ApplicationRepository repository,
        ApplicationMapper mapper
    ) {
        this.eventPublisher = eventPublisher;
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void publishReadyForContract(ApplicationDocument doc) {
        var deal = doc.getDealStructure();
        var vehicle = doc.getVehicle();
        var primary = doc.getPrimaryApplicant();
        String coBuyerNames = doc.getCoApplicants() == null ? null : doc.getCoApplicants().stream()
            .map(applicant -> applicant.getFirstName() + " " + applicant.getLastName())
            .collect(Collectors.joining(" / "));
        var address = primary.getAddress();
        String buyerAddress = address == null ? null : String.join(", ",
            java.util.stream.Stream.of(address.getAddressLine1(), address.getAddressLine2(), address.getCity(),
                address.getState(), address.getPostalCode()).filter(value -> value != null && !value.isBlank()).toList());
        BigDecimal netTradeEquity = deal.tradeInAllowance() == null ? BigDecimal.ZERO : deal.tradeInAllowance();
        if (deal.tradeInPayoff() != null) netTradeEquity = netTradeEquity.subtract(deal.tradeInPayoff());
        TilaDealDetails dealDetails = new TilaDealDetails(
            vehicle.purchasePrice(), deal.downPayment(), deal.tradeInAllowance(), deal.tradeInPayoff(),
            deal.gapInsuranceAmount(), deal.warrantyAmount(), deal.fees());
        BigDecimal amountFinanced = doc.getSnapshot() != null ? doc.getSnapshot().approvedAmount()
            : deal.requestedLoanAmount();
        BigDecimal apr = doc.getSnapshot() == null ? null : doc.getSnapshot().contractApr();
        int tenorMonths = deal.tenorMonths();
        TilaContractRequest tilaContractRequest = new TilaContractRequest(
            doc.getId(),
            "Premier Dealership Group",
            "100 Auto Mall Parkway, Austin, TX",
            primary.getFirstName() + " " + primary.getLastName(),
            coBuyerNames,
            buyerAddress,
            vehicle.vin(),
            vehicle.year() + " " + vehicle.make() + " " + vehicle.model() + " " + vehicle.trim(),
            vehicle.mileage(),
            apr,
            BigDecimal.ZERO,
            amountFinanced,
            BigDecimal.ZERO,
            tenorMonths,
            BigDecimal.ZERO,
            LocalDate.now().plusMonths(1).withDayOfMonth(1),
            vehicle.purchasePrice(),
            deal.downPayment(),
            netTradeEquity,
            deal.gapInsuranceAmount(),
            deal.warrantyAmount(),
            null, null, null, null, null, null,
            dealDetails);

        ApplicationReadyForContractPayload payload = new ApplicationReadyForContractPayload(
            doc.getId(),
            doc.getDealerId(),
            doc.getCustomerId(),
            primary.getFirstName() + " " + primary.getLastName(),
            vehicle.vin(),
            amountFinanced,
            apr,
            tenorMonths,
            Instant.now(),
            dealDetails,
            tilaContractRequest);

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
