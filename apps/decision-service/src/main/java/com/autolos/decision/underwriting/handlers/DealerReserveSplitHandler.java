package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.decision.client.DealerServiceClient;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Component
@Order(6)
@RequiredArgsConstructor
@Slf4j
public class DealerReserveSplitHandler implements UnderwritingHandler {

    private final DealerServiceClient dealerServiceClient;

    @Override
    public void handle(UnderwritingContext context) {

        log.info("starting dealer split...");
        DealStructureDto dealStructure = context.getDealStructure();
        ApplicationSubmittedPayload app = context.getApp();

        BigDecimal requestedMarkup = dealStructure.dealerMarkupRate() != null ? dealStructure.dealerMarkupRate() : BigDecimal.ZERO;
        DealerReserveDetails dealerReserve = calculateDealerReserve(
            app.applicationId(),
            app.dealerId(),
            context.getTier(),
            dealStructure.tenorMonths(),
            context.getTotalFinanced(),
            requestedMarkup
        );
        context.setDealerReserve(dealerReserve);
        context.setBuyRate(dealerReserve.finalBuyRate());
        context.setContractApr(dealerReserve.contractApr());
        context.setContractMonthlyPayment(dealerReserve.contractMonthlyPayment());
    }

    private DealerReserveDetails calculateDealerReserve(
        String applicationId,
        String dealerId,
        CreditTier tier,
        int tenor,
        BigDecimal principal,
        BigDecimal requestedMarkup) {

        int requestedMarkupBps = toBasisPoints(requestedMarkup);
        int discountBps = toBasisPoints(BigDecimal.ZERO);
        DealerReserveCalculationRequest request = new DealerReserveCalculationRequest(
            applicationId,
            principal,
            tenor,
            determineBuyRate(tier),
            requestedMarkupBps,
            discountBps
        );
        Optional<DealerReserveDetails> reserve = dealerServiceClient.getDealerReserve(dealerId, request);
        if (reserve.isEmpty()) {
            throw new IllegalStateException("Dealer service returned an empty reserve calculation");
        }
        return reserve.get();
    }

    private int toBasisPoints(BigDecimal rate) {
        return (rate == null ? BigDecimal.ZERO : rate.max(BigDecimal.ZERO))
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .intValueExact();
    }

    public BigDecimal determineBuyRate(CreditTier tier) {
        return switch (tier) {
            case SUPER_PRIME -> BigDecimal.valueOf(5.49);
            case PRIME -> BigDecimal.valueOf(6.99);
            case NEAR_PRIME -> BigDecimal.valueOf(9.49);
            default -> BigDecimal.valueOf(13.99);
        };
    }

}
