package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;

import java.time.Instant;

public interface ApplicationFundingService {
    ApplicationResponse requestFunding(String applicationId);
    void recordLoanFunded(String applicationId, String loanId, Instant fundedAt);
}
