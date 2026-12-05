package com.autolos.contracts.credit;

import java.math.BigDecimal;
import java.util.List;

public record CreditBureauReportResponse(
        String reportId,
        String applicantTaxId,
        int creditScore,
        String creditTier,
        BigDecimal totalMonthlyDebtObligations,
        int openAutoLoansCount,
        boolean hasBankruptcy,
        List<TradelineItem> tradelines,
        List<String> derogatoryRemarks) {}