package com.autolos.application.service;

import com.autolos.application.domain.LoanApplicationDocument;

public interface ApplicationContractService {
    void publishReadyForContract(LoanApplicationDocument doc);
    void recordContractGenerated(String applicationId, String contractId, String contractDocumentId);
}
