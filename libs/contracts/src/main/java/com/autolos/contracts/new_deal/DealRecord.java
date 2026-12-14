package com.autolos.contracts.new_deal;

import java.math.BigDecimal;
import java.util.List;

public record DealRecord(
    String scenarioId,
    boolean selected,
    BigDecimal vehicleSellingPrice,
    BigDecimal cashDownPayment,
    int requestedTermMonths,
    BigDecimal dealerProposedApr,
    int dealerMarkupBps,
    BigDecimal documentationFee,
    BigDecimal registrationAndTaxFee,
    TradeInRecord tradeInDetails,
    List<AnciliaryProductRecord> ancillaryProductRecords
) {

}
