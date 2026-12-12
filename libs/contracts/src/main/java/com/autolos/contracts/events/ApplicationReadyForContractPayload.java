package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;
import com.autolos.contracts.dto.TilaDealDetails;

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
        TilaDealDetails tilaDealDetails) {

    public ApplicationReadyForContractPayload(String applicationId, String dealerId, String customerId,
            String customerName, String vin, BigDecimal amountFinanced, BigDecimal contractApr,
            int tenorMonths, Instant approvedAt) {
        this(applicationId, dealerId, customerId, customerName, vin, amountFinanced, contractApr,
                tenorMonths, approvedAt, null);
    }
}
