package com.autolos.decision.rateRefresh.impl;

import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.RateRefreshRequest;
import com.autolos.contracts.dto.RateRefreshResponse;
import com.autolos.contracts.enums.CreditTier;
import com.autolos.decision.dealerReserve.DealerReserveService;
import com.autolos.decision.rateRefresh.RateRefreshService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class RateRefreshServiceImpl implements RateRefreshService {

    private final DealerReserveService dealerReserveService;

    @Override
    public RateRefreshResponse refreshRate(RateRefreshRequest request) {
        CreditTier tier = CreditTier.valueOf(request.creditTier());
        DealerReserveDetails reserve = dealerReserveService.calculateDealerReserve(
            request.applicationId(),
            request.dealerId(),
            tier,
            request.tenorMonths(),
            request.totalFinanced(),
            request.dealerMarkupRate(),
            BigDecimal.ZERO
        );

        return new RateRefreshResponse(
            reserve.finalBuyRate(),
            reserve.contractApr(),
            reserve
        );
    }

}
