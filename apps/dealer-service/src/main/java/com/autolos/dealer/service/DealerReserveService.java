package com.autolos.dealer.service;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;

public interface DealerReserveService {
    DealerReserveDetails calculateReserve(String dealerId, DealerReserveCalculationRequest request);
}
