package com.autolos.document.service;

import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.events.ContractGeneratedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.dto.TilaDealDetails;
import com.autolos.contracts.dto.TilaFeeDto;
import com.autolos.document.storage.StoragePort;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class ContractGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ContractGenerationService.class);

    private final StoragePort storagePort;
    private final EventPublisher eventPublisher;
    private final TilaDisclosureCalculator calculator;

    public ContractGenerationService(StoragePort storagePort, EventPublisher eventPublisher, TilaDisclosureCalculator calculator) {
        this.storagePort = storagePort;
        this.eventPublisher = eventPublisher;
        this.calculator = calculator;
    }

    public void generateContract(ApplicationReadyForContractPayload payload) {
        String contractId = "CTR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String documentId = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String storageKey = payload.applicationId() + "/" + contractId + "_promissory_note.json";

        TilaDisclosureCalculator.TilaSchedule schedule = calculator.calculate(
                payload.amountFinanced(),
                payload.contractApr(),
                payload.tenorMonths()
        );

        String contractJson = """
        {
          "contractId": "%s",
          "applicationId": "%s",
          "dealerId": "%s",
          "customerId": "%s",
          "borrowerName": "%s",
          "vehicleVin": "%s",
          "federalTruthInLendingDisclosures": {
            "annualPercentageRate": "%s%%",
            "financeCharge": "$%s",
            "amountFinanced": "$%s",
            "totalOfPayments": "$%s",
            "numberOfPayments": %d,
            "monthlyPaymentAmount": "$%s"
          },
          "tilaItemization": %s,
          "governingLaw": "Uniform Consumer Credit Code (UCCC)",
          "lienholder": "Auto-LOS Capital Lending Services, Inc.",
          "generatedAt": "%s"
        }
        """.formatted(
                contractId,
                payload.applicationId(),
                payload.dealerId(),
                payload.customerId(),
                payload.customerName(),
                payload.vin(),
                schedule.contractApr(),
                schedule.financeCharge(),
                schedule.amountFinanced(),
                schedule.totalOfPayments(),
                schedule.tenorMonths(),
                schedule.monthlyPayment(),
                itemizationJson(payload.tilaDealDetails()),
                Instant.now()
        );

        byte[] contractBytes = contractJson.getBytes(StandardCharsets.UTF_8);
        storagePort.store(storageKey, new ByteArrayInputStream(contractBytes), contractBytes.length, "application/json");

        log.info("[CONTRACT GENERATED] AppId='{}', ContractId='{}', DocId='{}', MonthlyPayment='${}'",
                payload.applicationId(), contractId, documentId, schedule.monthlyPayment());

        ContractGeneratedPayload eventPayload = new ContractGeneratedPayload(
                contractId,
                payload.applicationId(),
                documentId,
                storageKey,
                Instant.now()
        );

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ContractGeneratedPayload> event = DomainEvent.of(
                "CONTRACT_GENERATED",
                payload.applicationId(),
                correlationId,
                eventPayload
        );

        eventPublisher.publish(event);
    }

    private String itemizationJson(TilaDealDetails details) {
        if (details == null) return "null";
        String fees = details.fees().stream().map(this::feeJson)
                .collect(java.util.stream.Collectors.joining(","));
        return "{\"cashPrice\":" + jsonNumber(details.cashPrice())
                + ",\"downPayment\":" + jsonNumber(details.downPayment())
                + ",\"tradeInAllowance\":" + jsonNumber(details.tradeInAllowance())
                + ",\"tradeInPayoff\":" + jsonNumber(details.tradeInPayoff())
                + ",\"netTradeEquity\":" + jsonNumber(details.netTradeEquity())
                + ",\"gapInsuranceAmount\":" + jsonNumber(details.gapInsuranceAmount())
                + ",\"warrantyAmount\":" + jsonNumber(details.warrantyAmount())
                + ",\"fees\":[" + fees + "]}";
    }

    private String feeJson(TilaFeeDto fee) {
        return "{\"description\":\"" + escapeJson(fee.description())
                + "\",\"amount\":" + jsonNumber(fee.amount())
                + ",\"paidTo\":\"" + escapeJson(fee.paidTo())
                + "\",\"includedInAmountFinanced\":" + fee.includedInAmountFinanced() + "}";
    }

    private String jsonNumber(java.math.BigDecimal value) {
        return value == null ? "null" : value.toPlainString();
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
