package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.decision.client.CollateralServiceClient;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class CollateralValuationHandler implements UnderwritingHandler {

    private final CollateralServiceClient collateralServiceClient;

    @Override
    public void handle(UnderwritingContext context) {
        log.info("[COLLATERAL VALUATION] Starting collateral valuation handler...");
        ApplicationSubmittedPayload app = context.getApp();
        VehicleValuationRequest valReq = new VehicleValuationRequest(
            app.vehicle().vin(),
            app.vehicle().make(),
            app.vehicle().model(),
            app.vehicle().year(),
            app.vehicle().mileage(),
            app.vehicle().condition().toString(),
            app.vehicle().purchasePrice(),
            app.dealStructure().tenorMonths()
        );
        VehicleValuationResponse valuation = collateralServiceClient.getValuation(valReq).get();
        context.setValuation(valuation);
        context.setCollateralEligible(valuation.eligibleForFinancing());
        if (!valuation.eligibleForFinancing()) {
            context.getAdverseReasons().addAll(valuation.knockoutReasons());
        }
    }
}
