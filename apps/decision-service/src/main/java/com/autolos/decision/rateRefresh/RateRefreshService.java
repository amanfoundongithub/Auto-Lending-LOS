package com.autolos.decision.rateRefresh;

import com.autolos.contracts.dto.RateRefreshRequest;
import com.autolos.contracts.dto.RateRefreshResponse;

public interface RateRefreshService {
    RateRefreshResponse refreshRate(RateRefreshRequest request);
}
