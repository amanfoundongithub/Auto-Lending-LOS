package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.contracts.dto.PaystubVerificationRequest;

public interface ApplicationIncomeVerificationService {
    ApplicationResponse verifyPaystubIncome(String applicationId, PaystubVerificationRequest request);
}
