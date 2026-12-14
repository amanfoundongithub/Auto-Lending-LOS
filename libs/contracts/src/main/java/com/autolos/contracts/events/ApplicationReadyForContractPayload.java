package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;
import com.autolos.contracts.dto.TilaDealDetails;
import com.autolos.contracts.dto.TilaContractRequest;

public record ApplicationReadyForContractPayload(
        String applicationId,
        String dealerId,
        String customerId,
        String customerName,
        String vin,
        BigDecimal amountFinanced,
        BigDecimal contractApr,
        int tenorMonths,
        Instant approvedAt,
        TilaDealDetails tilaDealDetails,
        TilaContractRequest tilaContractRequest) {

    public ApplicationReadyForContractPayload(String applicationId, String dealerId, String customerId,
            String customerName, String vin, BigDecimal amountFinanced, BigDecimal contractApr,
            int tenorMonths, Instant approvedAt, TilaDealDetails tilaDealDetails) {
        this(applicationId, dealerId, customerId, customerName, vin, amountFinanced, contractApr,
                tenorMonths, approvedAt, tilaDealDetails, null);
    }

    public ApplicationReadyForContractPayload(String applicationId, String dealerId, String customerId,
            String customerName, String vin, BigDecimal amountFinanced, BigDecimal contractApr,
            int tenorMonths, Instant approvedAt) {
        this(applicationId, dealerId, customerId, customerName, vin, amountFinanced, contractApr,
                tenorMonths, approvedAt, null);
    }
}
