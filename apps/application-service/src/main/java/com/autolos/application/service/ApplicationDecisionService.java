package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.events.DecisionRenderedPayload;

public interface ApplicationDecisionService {
    void updateDecision(String applicationId, DecisionRenderedPayload payload);
    ApplicationResponse applyUnderwriterDecision(String applicationId, ManualUnderwritingDecisionRequest request);

}
