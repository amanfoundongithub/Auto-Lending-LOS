package com.autolos.fraud.service;

import com.autolos.contracts.dto.FraudAssessmentResponse;
import com.autolos.contracts.dto.FraudEvaluateRequest;
import com.autolos.contracts.dto.ResolveFraudCaseRequest;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.fraud.domain.FraudCaseDocument;

import java.util.List;

public interface FraudRuleEngineService {

    FraudAssessmentResponse evaluate(FraudEvaluateRequest req);
    FraudAssessmentResponse requestReview(FraudEvaluateRequest req);
    FraudAssessmentResponse getByApplicationId(String applicationId);

    List<FraudCaseDocument> listCases(FraudDisposition status);
    FraudAssessmentResponse resolveCase(String caseId, ResolveFraudCaseRequest request, String analystUserId);
}
