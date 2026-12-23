package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@Order(5)
@RequiredArgsConstructor
@Slf4j
public class TotalAmountToFinanceHandler implements UnderwritingHandler {

    @Override
    public void handle(UnderwritingContext context) {
        log.info("Starting handler for total amount...");
        DealStructureDto dealStructure = context.getDealStructure();
        ApplicationSubmittedPayload app = context.getApp();
        VehicleValuationResponse valuation = context.getValuation();
        BigDecimal totalFinanced = dealStructure.requestedLoanAmount()
            .add(context.getNegativeEquity())
            .add(dealStructure.gapInsuranceAmount() != null ? dealStructure.gapInsuranceAmount() : BigDecimal.ZERO)
            .add(dealStructure.warrantyAmount() != null ? dealStructure.warrantyAmount() : BigDecimal.ZERO);

        BigDecimal collateralBase = getCollateralBase(app, valuation);

        context.setTotalFinanced(totalFinanced);
        context.setCollateralBase(collateralBase);
        context.setLtv(totalFinanced
            .divide(collateralBase, 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(100))
            .setScale(2, RoundingMode.HALF_UP));

    }

    private static BigDecimal getCollateralBase(ApplicationSubmittedPayload app, VehicleValuationResponse valuation) {
        BigDecimal documentedBookValue = app.vehicleDetails() == null ? null : app.vehicleDetails().verifiedBookValue();
        BigDecimal documentedMsrp = app.vehicleDetails() == null ? null : app.vehicleDetails().msrp();
        return (valuation != null && valuation.wholesaleValue().compareTo(BigDecimal.ZERO) > 0)
            ? valuation.wholesaleValue()
            : documentedBookValue != null && documentedBookValue.compareTo(BigDecimal.ZERO) > 0
            ? documentedBookValue
            : documentedMsrp != null && documentedMsrp.compareTo(BigDecimal.ZERO) > 0
            ? documentedMsrp : app.vehicle().purchasePrice();
    }

}
