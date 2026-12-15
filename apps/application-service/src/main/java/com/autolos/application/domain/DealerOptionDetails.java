package com.autolos.application.domain;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DealerOptionDetails {

    private String scenarioId;
    private boolean selected;

    private BigDecimal vehicleSellingPrice;
    private BigDecimal cashDownPayment;
    private int requestedTermMonths;
    private BigDecimal dealerProposedApr;
    private int dealerMarkupBps;
    private BigDecimal documentationFee;
    private BigDecimal registrationAndTaxFee;

    private TradeInDetails tradeInDetails;
    private List<AncillaryProductDetails> ancillaryProductRecords;

    // Server calculated
    private BigDecimal netTradeInEquity;       // allowanceAmount - payoffAmount
    private BigDecimal totalAncillaryAmount;   // Sum of ancillaryProducts
    private BigDecimal netAmountFinanced;      // sellingPrice + fees + ancillary - downPayment - netTradeEquity
    private BigDecimal estimatedMonthlyPayment;
    private BigDecimal preliminaryLtvPercent;
    private BigDecimal preliminaryPtiPercent;
    private BigDecimal preliminaryDtiPercent;

}
