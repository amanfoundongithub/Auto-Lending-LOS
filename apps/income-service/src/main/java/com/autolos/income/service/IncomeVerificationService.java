package com.autolos.income.service;

import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.income.models.AnalyzeBankCashflowRequest;
import com.autolos.income.models.IncomeAssessmentResponse;
import com.autolos.income.models.VerifyPaystubRequest;
import com.autolos.income.models.VerifyTaxReturnRequest;

public interface IncomeVerificationService {
    void                     initializeFromSubmission(ApplicationSubmittedPayload payload, String eventId);
    QualifyingIncomeSummary  getQualifyingSummary(String applicationId);
    IncomeAssessmentResponse getDetailedAssessment(String applicationId);
    IncomeAssessmentResponse verifyPaystub(String applicationId, VerifyPaystubRequest request, String actorId);
    IncomeAssessmentResponse verifyTaxReturn(String applicationId, VerifyTaxReturnRequest request, String actorId);
    IncomeAssessmentResponse analyzeBankCashflow(String applicationId, AnalyzeBankCashflowRequest request, String actorId);
    void                     handleIncomeDocumentUploaded(String eventId, com.autolos.contracts.events.DocumentUploadedPayload payload);
}
