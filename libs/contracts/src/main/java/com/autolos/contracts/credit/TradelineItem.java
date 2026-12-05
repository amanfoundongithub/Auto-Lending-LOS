package com.autolos.contracts.credit;

import java.math.BigDecimal;

public record TradelineItem(
        String creditorName,
        String accountType, // e.g. AUTO, REVOLVING, MORTGAGE, STUDENT_LOAN
        BigDecimal balance,
        BigDecimal monthlyPayment,
        int pastDueMonthsCount) {}