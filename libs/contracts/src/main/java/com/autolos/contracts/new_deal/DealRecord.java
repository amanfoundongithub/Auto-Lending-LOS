package com.autolos.contracts.new_deal;

import java.util.List;

public record DealRecord(
    String scenarioId,
    boolean selected,
    float vehicleSellingPrice,
    float cashDownPayment,
    int requestedTermMonths,
    float dealerProposedApr,
    int dealerMarkupBps,
    float documentationFee,
    float registrationAndTaxFee,
    TradeInRecord tradeInDetails,
    List<AnciliaryProductRecord> ancillaryProductRecords
) {

}
