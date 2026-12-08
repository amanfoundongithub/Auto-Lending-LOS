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
        int tenorMonths,
        BigDecimal buyRateMonthlyPayment,
        BigDecimal contractMonthlyPayment,
        BigDecimal totalInterestSpread,
        BigDecimal dealerSplitRatio,
        BigDecimal upfrontReserveDisbursement,
        BigDecimal lenderRetainedReserve,
        boolean subjectToNinetyDayRecourse
) {}