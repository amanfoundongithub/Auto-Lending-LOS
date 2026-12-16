package com.autolos.income.models;

import com.autolos.contracts.enums.IncomeAssessmentStatus;
import com.autolos.contracts.enums.IncomeVerificationMethod;
import com.autolos.income.domain.ApplicantIncomeBreakdown;
import com.autolos.income.domain.CashFlowRiskSignals;
import com.autolos.income.domain.IncomeAssessmentDocument;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record IncomeAssessmentResponse(
    String assessmentId,
    String applicationId,
    IncomeAssessmentStatus status,
    IncomeVerificationMethod verificationMethod,
    BigDecimal totalStatedMonthlyIncome,
    BigDecimal totalQualifyingMonthlyIncome,
    BigDecimal incomeVariancePercent,
    List<ApplicantIncomeBreakdown> applicantBreakdowns,
    CashFlowRiskSignals cashFlowSignals,
    String verifiedBy,
    Instant updatedAt
) {
    public static IncomeAssessmentResponse from(IncomeAssessmentDocument doc) {
        return new IncomeAssessmentResponse(
            doc.getAssessmentId(),
            doc.getApplicationId(),
            doc.getStatus(),
            doc.getVerificationMethod(),
            doc.getTotalStatedMonthlyIncome(),
            doc.getTotalQualifyingMonthlyIncome(),
            doc.getIncomeVariancePercent(),
            doc.getApplicantBreakdowns(),
            doc.getCashFlowSignals(),
            doc.getVerifiedBy(),
            doc.getUpdatedAt()
        );
    }
}
