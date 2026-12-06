package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.util.Optional;

public interface LoanApplicationService {

    ApplicationResponse createDraft(CreateApplicationRequest request);

    ApplicationResponse submit(String applicationId);

    Optional<ApplicationResponse> getById(String applicationId);

    void updateDecision(String applicationId, DecisionRenderedPayload payload);

    void attachUploadedDocument(String applicationId, String documentType, String documentId);

    ApplicationResponse verifyStipulation(String applicationId, String stipCode, String underwriterId);

    ApplicationResponse waiveStipulation(String applicationId, String stipCode, String underwriterId);

    void recordContractGenerated(String applicationId, String contractId, String contractDocumentId);
}