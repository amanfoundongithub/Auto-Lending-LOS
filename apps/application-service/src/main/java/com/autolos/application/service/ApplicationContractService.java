package com.autolos.application.service;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.models.ApplicationResponse;

public interface ApplicationContractService {
    void publishReadyForContract(ApplicationDocument doc);
    void generateTilaContractDocument(ApplicationDocument doc);
    void recordContractGenerated(String applicationId, String contractId, String contractDocumentId);
    ApplicationResponse signContract(String applicationId, String signerRole, String signerName, String ipAddress);
}
