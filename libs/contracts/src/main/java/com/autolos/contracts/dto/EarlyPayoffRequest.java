package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EarlyPayoffRequest(
        String loanId,
        String payoffSource, // e.g., "REFINANCE_EXTERNAL", "CUSTOMER_CASH"
        LocalDate payoffDate,
        BigDecimal payoffAmount
) {}