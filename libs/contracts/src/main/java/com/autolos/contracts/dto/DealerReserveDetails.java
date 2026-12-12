package com.autolos.contracts.dto;

import com.autolos.contracts.enums.DealerTier;
import java.math.BigDecimal;

public record DealerReserveDetails(
        String dealerId,
        DealerTier appliedTier,
        BigDecimal baseBuyRate,
        BigDecimal finalBuyRate,
        BigDecimal markupRate,
        BigDecimal contractApr,
        BigDecimal approvedAmount,
        Integer tenorMonths,
        BigDecimal buyRateMonthlyPayment,
        BigDecimal contractMonthlyPayment,
        BigDecimal totalInterestSpread,
        BigDecimal dealerSplitRatio,
        BigDecimal upfrontReserveDisbursement,
        BigDecimal lenderRetainedReserve,
        Boolean subjectToNinetyDayRecourse
) {
    public DealerReserveDetails {
        // Older Mongo documents may not contain this field. Treat absence as
        // no recourse while keeping the accessor non-null for callers.
        subjectToNinetyDayRecourse = Boolean.TRUE.equals(subjectToNinetyDayRecourse);
    }
}
