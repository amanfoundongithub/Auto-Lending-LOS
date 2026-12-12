package com.autolos.application.service;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.contracts.dto.PaystubVerificationRequest;
import java.util.List;

public interface LoanApplicationService {

    ApplicationResponse reRateApplication(String applicationId);

    List<ApplicationResponse> getManualReviewQueue();

    ApplicationResponse verifyPaystubIncome(String applicationId, PaystubVerificationRequest request);

    void generateTilaContractDocument(LoanApplicationDocument doc);
}
