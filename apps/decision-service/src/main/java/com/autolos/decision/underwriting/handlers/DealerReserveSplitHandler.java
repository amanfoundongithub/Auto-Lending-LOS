package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.decision.dealerReserve.DealerReserveService;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Order(6)
@RequiredArgsConstructor
@Slf4j
public class DealerReserveSplitHandler implements UnderwritingHandler {

    private final DealerReserveService dealerReserveService;

    @Override
    public void handle(UnderwritingContext context) {

        log.info("starting dealer split...");
        DealStructureDto dealStructure = context.getDealStructure();
        ApplicationSubmittedPayload app = context.getApp();

        BigDecimal requestedMarkup = dealStructure.dealerMarkupRate() != null ? dealStructure.dealerMarkupRate() : BigDecimal.ZERO;
        DealerReserveDetails dealerReserve = dealerReserveService.calculateDealerReserve(
            app.applicationId(),
            app.dealerId(),
            context.getTier(),
            dealStructure.tenorMonths(),
            context.getTotalFinanced(),
            requestedMarkup,
            BigDecimal.ZERO
        );
        context.setDealerReserve(dealerReserve);
        context.setBuyRate(dealerReserve.finalBuyRate());
        context.setContractApr(dealerReserve.contractApr());
        context.setContractMonthlyPayment(dealerReserve.contractMonthlyPayment());
    }

}
