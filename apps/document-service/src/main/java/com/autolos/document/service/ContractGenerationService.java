package com.autolos.document.service;

import com.autolos.contracts.events.ApplicationReadyForContractPayload;
import com.autolos.contracts.events.ContractGeneratedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.dto.TilaDealDetails;
import com.autolos.contracts.dto.TilaContractRequest;
import com.autolos.contracts.dto.TilaFeeDto;
import com.autolos.document.storage.StoragePort;
import com.autolos.document.service.TilaContractPdfRenderer;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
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
    private final TilaContractPdfRenderer pdfRenderer;

    public ContractGenerationService(
            StoragePort storagePort,
            EventPublisher eventPublisher,
            TilaDisclosureCalculator calculator,
            TilaContractPdfRenderer pdfRenderer) {
        this.storagePort = storagePort;
        this.eventPublisher = eventPublisher;
        this.calculator = calculator;
        this.pdfRenderer = pdfRenderer;
    }

    public void generateContract(ApplicationReadyForContractPayload payload) {
        String contractId = "CTR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String documentId = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String jsonStorageKey = payload.applicationId() + "/" + contractId + "_promissory_note.json";
        String pdfStorageKey = payload.applicationId() + "/" + documentId + ".pdf";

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
        storagePort.store(jsonStorageKey, new ByteArrayInputStream(contractBytes), contractBytes.length, "application/json");

        TilaContractRequest pdfRequest = toPdfRequest(payload, schedule);
        byte[] pdfBytes = pdfRenderer.renderContractPdf(pdfRequest);
        storagePort.store(pdfStorageKey, new ByteArrayInputStream(pdfBytes), pdfBytes.length, "application/pdf");

        log.info("[CONTRACT GENERATED] AppId='{}', ContractId='{}', PdfDocId='{}', Size='{} bytes', MonthlyPayment='${}'",
                payload.applicationId(), contractId, documentId, pdfBytes.length, schedule.monthlyPayment());

        ContractGeneratedPayload eventPayload = new ContractGeneratedPayload(
                contractId,
                payload.applicationId(),
                documentId,
                pdfStorageKey,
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

    private TilaContractRequest toPdfRequest(
            ApplicationReadyForContractPayload payload,
            TilaDisclosureCalculator.TilaSchedule schedule) {
        TilaContractRequest template = payload.tilaContractRequest();
        if (template == null) {
            template = new TilaContractRequest(
                    payload.applicationId(), "Auto-LOS Dealer", null, payload.customerName(), null, null,
                    payload.vin(), payload.vin(), 0, payload.contractApr(), null, payload.amountFinanced(),
                    null, payload.tenorMonths(), null, null, payload.amountFinanced(), BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null, null, null, null, null, null,
                    payload.tilaDealDetails());
        }
        return new TilaContractRequest(
                template.applicationId(), template.dealerName(), template.dealerAddress(),
                template.primaryBuyerName(), template.coBuyerName(), template.buyerAddress(),
                template.vin(), template.vehicleDescription(), template.mileage(),
                schedule.contractApr(), schedule.financeCharge(), schedule.amountFinanced(),
                schedule.totalOfPayments(), schedule.tenorMonths(), schedule.monthlyPayment(),
                template.firstPaymentDate(), template.cashPrice(), template.downPayment(),
                template.netTradeAllowance(), template.gapInsuranceAmount(), template.warrantyAmount(),
                template.primarySignatureId(), template.primarySignatureTimestamp(), template.primarySignatureIp(),
                template.coBuyerSignatureId(), template.coBuyerSignatureTimestamp(), template.coBuyerSignatureIp(),
                template.dealDetails(), template.coBuyerSignatures(), template.dealerSignatureIp(),
                template.dealerSignatureId(), template.dealerSignatureTimestamp());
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
