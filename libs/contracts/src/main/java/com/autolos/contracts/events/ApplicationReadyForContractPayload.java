package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

public record ApplicationReadyForContractPayload(
        String applicationId,
        String dealerId,
        String customerId,
        String customerName,
        String vin,
        BigDecimal amountFinanced,
        BigDecimal contractApr,
        int tenorMonths,
        Instant approvedAt) {}