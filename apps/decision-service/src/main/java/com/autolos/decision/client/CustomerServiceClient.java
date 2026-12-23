package com.autolos.decision.client;

import com.autolos.contracts.dto.CustomerExposureResponse;

import java.util.Optional;

public interface CustomerServiceClient {
    Optional<CustomerExposureResponse> getExposure(String customerId);
}
