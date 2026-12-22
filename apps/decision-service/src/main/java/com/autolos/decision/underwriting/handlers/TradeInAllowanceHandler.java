package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Order(4)
@RequiredArgsConstructor
@Slf4j
public class TradeInAllowanceHandler implements UnderwritingHandler {


    @Override
    public void handle(UnderwritingContext context) {
        log.info("Starting trade in handler...");
        DealStructureDto dealStructure = context.getDealStructure();
        BigDecimal tradeAllowance = dealStructure.tradeInAllowance() != null ? dealStructure.tradeInAllowance() : BigDecimal.ZERO;
        BigDecimal tradePayoff = dealStructure.tradeInPayoff() != null ? dealStructure.tradeInPayoff() : BigDecimal.ZERO;

        BigDecimal netTradeEquity = tradeAllowance.subtract(tradePayoff);
        BigDecimal negativeEquity = netTradeEquity.compareTo(BigDecimal.ZERO) < 0 ? netTradeEquity.abs() : BigDecimal.ZERO;

        BigDecimal maxAllowableNegativeEquity = switch (context.getTier()) {
            case SUPER_PRIME, PRIME -> BigDecimal.valueOf(6000.00);
            case NEAR_PRIME -> BigDecimal.valueOf(3500.00);
            default -> BigDecimal.valueOf(1500.00);
        };

        if (negativeEquity.compareTo(maxAllowableNegativeEquity) > 0) {
            context.getAdverseReasons().add("EXCESSIVE_NEGATIVE_EQUITY: Negative equity $" + negativeEquity
                + " exceeds tier ceiling of $" + maxAllowableNegativeEquity);
        }

        if (negativeEquity.compareTo(BigDecimal.ZERO) > 0) {
            context.getStips().add("PRIOR_LIENHOLDER_PAYOFF_LETTER");
            if (dealStructure.gapInsuranceAmount() == null || dealStructure.gapInsuranceAmount().compareTo(BigDecimal.ZERO) == 0) {
                context.getStips().add("MANDATORY_GAP_INSURANCE_ELECTION");
            }
        }

        context.setNegativeEquity(negativeEquity);
    }

}
