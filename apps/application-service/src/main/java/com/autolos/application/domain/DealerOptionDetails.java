package com.autolos.application.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DealerOptionDetails {

    private String scenarioId;
    private boolean selected;

    private float vehicleSellingPrice;
    private float cashDownPayment;
    private int requestedTermMonths;
    private float dealerProposedApr;
    private int dealerMarkupBps;
    private float documentationFee;
    private float registrationAndTaxFee;

    private TradeInDetails tradeInDetails;
    private List<AnciliaryProductDetails> ancillaryProductRecords;

    // Server calculated
    private float netTradeInEquity;       // allowanceAmount - payoffAmount
    private float totalAncillaryAmount;   // Sum of ancillaryProducts
    private float netAmountFinanced;      // sellingPrice + fees + ancillary - downPayment - netTradeEquity
    private float estimatedMonthlyPayment;
    private float preliminaryLtvPercent;
    private float preliminaryPtiPercent;
    private float preliminaryDtiPercent;


}
