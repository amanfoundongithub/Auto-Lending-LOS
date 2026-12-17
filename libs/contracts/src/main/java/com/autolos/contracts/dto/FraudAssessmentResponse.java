package com.autolos.contracts.dto;

import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.enums.FraudRecommendedAction;
import com.autolos.contracts.enums.FraudRiskLevel;

import java.time.Instant;
import java.util.List;

public record FraudAssessmentResponse(
    String assessmentId,
    String applicationId,
    int fraudScore,
    FraudRiskLevel riskLevel,
    FraudRecommendedAction recommendedAction,
    FraudDisposition disposition,
    boolean fundingBlocked,
    List<FraudSignalDto> triggeredSignals,
    String caseId,
    Instant evaluatedAt
) {}
