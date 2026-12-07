package com.autolos.application.service;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.dto.PaystubVerificationRequest;
import com.autolos.contracts.events.DecisionRenderedPayload;
import java.time.Instant;
import java.util.List;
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

    ApplicationResponse signContract(String applicationId, String signerRole, String signerName, String ipAddress);

    ApplicationResponse requestFunding(String applicationId);

    void recordLoanFunded(String applicationId, String loanId, Instant fundedAt);

    ApplicationResponse acceptCounterOffer(String applicationId, String acceptedBy);

    ApplicationResponse rejectCounterOffer(String applicationId, String reason);

    ApplicationResponse reRateApplication(String applicationId);

    List<ApplicationResponse> getManualReviewQueue();

    ApplicationResponse applyUnderwriterDecision(String applicationId, ManualUnderwritingDecisionRequest request);

    ApplicationResponse verifyPaystubIncome(String applicationId, PaystubVerificationRequest request);

    void generateTilaContractDocument(LoanApplicationDocument doc);
}