package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record EarlyPayoffResult(
        String loanId,
        String dealerId,
        LocalDate fundingDate,
        LocalDate payoffDate,
        long daysActive,
        boolean recourseTriggered,
        BigDecimal originalDealerReservePaid,
        BigDecimal clawbackAmountDue,
        String ledgerTransactionId,
        Instant processedAt
) {}