package com.autolos.decision.client;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;

import java.util.Optional;

public interface DealerServiceClient {
    Optional<DealerReserveDetails> getDealerReserve(String dealerId, DealerReserveCalculationRequest request);
}
