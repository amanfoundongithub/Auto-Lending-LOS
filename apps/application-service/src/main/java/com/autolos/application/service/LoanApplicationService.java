package com.autolos.application.service;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.contracts.dto.PaystubVerificationRequest;

public interface LoanApplicationService {


    ApplicationResponse verifyPaystubIncome(String applicationId, PaystubVerificationRequest request);

    void generateTilaContractDocument(LoanApplicationDocument doc);
}
