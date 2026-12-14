package com.autolos.contracts.events;

import com.autolos.contracts.dto.DealStructureDto;
import java.math.BigDecimal;
import java.util.List;

public record SubmissionDealScenario(
    String scenarioId,
    boolean selected,
    BigDecimal vehicleSellingPrice,
    BigDecimal cashDownPayment,
    int requestedTermMonths,
    BigDecimal dealerProposedApr,
    int dealerMarkupBps,
    BigDecimal documentationFee,
    BigDecimal registrationAndTaxFee,
    SubmissionTradeInDetails tradeInDetails,
    List<SubmissionAncillaryProduct> ancillaryProducts,
    BigDecimal netTradeInEquity,
    BigDecimal totalAncillaryAmount,
    BigDecimal netAmountFinanced,
    BigDecimal estimatedMonthlyPayment,
    BigDecimal preliminaryLtvPercent,
    BigDecimal preliminaryPtiPercent,
    BigDecimal preliminaryDtiPercent,
    DealStructureDto underwritingInputs
) {
    public SubmissionDealScenario {
        ancillaryProducts = ancillaryProducts == null ? List.of() : List.copyOf(ancillaryProducts);
    }

    public record SubmissionTradeInDetails(
        String vehicleIdentifier,
        int year,
        String manufacturer,
        String model,
        BigDecimal odometerMileage,
        BigDecimal allowanceAmount,
        BigDecimal payoffAmount,
        String lienholderName
    ) {}

    public record SubmissionAncillaryProduct(String code, String name, BigDecimal price) {}
}
