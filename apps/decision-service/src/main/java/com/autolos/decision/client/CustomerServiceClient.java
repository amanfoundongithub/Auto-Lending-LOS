package com.autolos.decision.client;

import com.autolos.contracts.dto.CustomerExposureResponse;

public interface CustomerServiceClient {
    CustomerExposureResponse getExposure(String customerId);
}
