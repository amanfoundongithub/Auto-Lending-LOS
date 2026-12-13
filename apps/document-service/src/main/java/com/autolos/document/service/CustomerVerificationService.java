package com.autolos.document.service;

import com.autolos.contracts.events.CustomerVerificationRequestedPayload;

public interface CustomerVerificationService {
    void processVerificationRequest(CustomerVerificationRequestedPayload request, String correlationId);
}
