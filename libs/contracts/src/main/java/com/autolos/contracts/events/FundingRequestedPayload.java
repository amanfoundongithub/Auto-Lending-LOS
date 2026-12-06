package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

public record FundingRequestedPayload(
        String applicationId,
        String dealerId,
        String customerId,
        String vin,
        BigDecimal amountFinanced,
        BigDecimal requestedLoanAmount,
        BigDecimal gapInsuranceAmount,
        BigDecimal warrantyAmount,
        BigDecimal priorLienholderPayoffAmount,
        String priorLienholderName,
        String priorLienholderAccountNumber,
        BigDecimal dealerReserveAmount,
        Integer reserveRecourseDays,
        BigDecimal contractApr,
        int tenorMonths,
        String contractId,
        Instant requestedAt
) {}