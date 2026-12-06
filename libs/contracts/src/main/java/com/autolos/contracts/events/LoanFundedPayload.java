package com.autolos.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record LoanFundedPayload(
        String loanId,
        String applicationId,
        String dealerId,
        String customerId,
        String vin,
        BigDecimal amountFinanced,
        BigDecimal contractApr,
        int tenorMonths,
        List<DisbursementSplit> disbursements,
        String contractId,
        Instant fundedAt) {

    public record DisbursementSplit(
            String recipientType,
            String recipientId,
            BigDecimal amount,
            String referenceCode) {}
}