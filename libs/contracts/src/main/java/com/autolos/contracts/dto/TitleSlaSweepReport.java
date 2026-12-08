package com.autolos.contracts.dto;

import java.util.List;

public record TitleSlaSweepReport(
        int totalTitlesEvaluated,
        int transitionedToOverdue,
        int transitionedToBuybackDemanded,
        List<String> overdueLoanIds,
        List<String> buybackDemandedLoanIds
) {}