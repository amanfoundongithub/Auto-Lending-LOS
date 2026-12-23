package com.autolos.decision.dealerReserve.impl;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.decision.client.DealerServiceClient;
import com.autolos.decision.dealerReserve.DealerReserveService;
import com.autolos.decision.utils.BpsUtility;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DealerReserveServiceImpl implements DealerReserveService {

    private final DealerServiceClient dealerServiceClient;

    @Override
    public DealerReserveDetails calculateDealerReserve(String applicationId, String dealerId, CreditTier tier, int tenor, BigDecimal principal, BigDecimal requestedMarkup) {
        int requestedMarkupBps = BpsUtility.toBasisPoints(requestedMarkup);
        int discountBps = BpsUtility.toBasisPoints(BigDecimal.ZERO);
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

    private BigDecimal determineBuyRate(CreditTier tier) {
        return switch (tier) {
            case SUPER_PRIME -> BigDecimal.valueOf(5.49);
            case PRIME -> BigDecimal.valueOf(6.99);
            case NEAR_PRIME -> BigDecimal.valueOf(9.49);
            default -> BigDecimal.valueOf(13.99);
        };
    }

}
