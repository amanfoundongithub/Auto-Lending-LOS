package com.autolos.application.service;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.models.ApplicationResponse;

public interface ApplicationContractService {
    void publishReadyForContract(LoanApplicationDocument doc);
    void recordContractGenerated(String applicationId, String contractId, String contractDocumentId);
    ApplicationResponse signContract(String applicationId, String signerRole, String signerName, String ipAddress);
}
