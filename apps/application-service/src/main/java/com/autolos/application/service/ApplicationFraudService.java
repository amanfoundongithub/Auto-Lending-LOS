package com.autolos.application.service;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.models.ApplicationResponse;

public interface ApplicationFraudService {
    ApplicationDocument evaluateSubmission(ApplicationDocument application);
    ApplicationResponse requestReview(String applicationId);
    void applyFraudHold(String applicationId, String caseId, int fraudScore);
    void clearFraudHold(String applicationId, String caseId);
    void declineForConfirmedFraud(String applicationId, String caseId);
}
