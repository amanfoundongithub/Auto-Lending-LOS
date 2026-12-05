package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.util.Optional;

public interface LoanApplicationService {

    public ApplicationResponse createDraft(CreateApplicationRequest request);
    public ApplicationResponse submit(String applicationId);
    public Optional<ApplicationResponse> getById(String applicationId);
    public void updateDecision(String applicationId, DecisionRenderedPayload payload);

}