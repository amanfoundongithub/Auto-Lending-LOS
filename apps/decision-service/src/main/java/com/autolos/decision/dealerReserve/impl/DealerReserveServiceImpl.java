package com.autolos.decision.dealerReserve.impl;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.decision.client.DealerServiceClient;
import com.autolos.decision.dealerReserve.DealerReserveService;
import com.autolos.decision.utils.BpsUtility;
import com.autolos.decision.utils.BuyRateUtility;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DealerReserveServiceImpl implements DealerReserveService {

    private final DealerServiceClient dealerServiceClient;

    @Override
    public DealerReserveDetails calculateDealerReserve(String applicationId, String dealerId, CreditTier tier, int tenor, BigDecimal principal, BigDecimal requestedMarkup, BigDecimal discretionaryDiscount) {
        int requestedMarkupBps = BpsUtility.toBasisPoints(requestedMarkup);
        int discountBps = BpsUtility.toBasisPoints(discretionaryDiscount);
        DealerReserveCalculationRequest request = new DealerReserveCalculationRequest(
            applicationId,
            principal,
            tenor,
            BuyRateUtility.determineBuyRate(tier),
            requestedMarkupBps,
            discountBps
        );
        Optional<DealerReserveDetails> reserve = dealerServiceClient.getDealerReserve(dealerId, request);
        if (reserve.isEmpty()) {
            throw new IllegalStateException("Dealer service returned an empty reserve calculation");
        }
        return reserve.get();
    }

}
