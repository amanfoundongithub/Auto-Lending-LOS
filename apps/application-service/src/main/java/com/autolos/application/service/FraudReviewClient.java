package com.autolos.application.service;

import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.domain.ApplicationDocument;
import com.autolos.contracts.dto.CoApplicantFraudInput;
import com.autolos.contracts.dto.FraudAssessmentResponse;
import com.autolos.contracts.dto.FraudEvaluateRequest;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FraudReviewClient {
    private final RestClient client;

    public FraudReviewClient(@Qualifier("fraudClient") RestClient client) {
        this.client = client;
    }

    public FraudAssessmentResponse evaluate(ApplicationDocument app, boolean manual) {
        ApplicantDetails primary = app.getPrimaryApplicant();
        var employment = primary.getEmployment();
        var snapshot = app.getSnapshot();
        List<CoApplicantFraudInput> coApplicants = app.getCoApplicants() == null ? List.of()
            : app.getCoApplicants().stream().map(co -> new CoApplicantFraudInput(
                co.getCustomerId(), co.getTaxIdentifier(), co.getEmail(), co.getMobileNumber(),
                co.getAddress() == null ? null : co.getAddress().getPostalCode(),
                co.getEmployment() == null ? null : co.getEmployment().getStatedGrossMonthlyIncome(),
                co.getEmployment() == null ? null : co.getEmployment().getVerifiedGrossMonthlyIncome(),
                snapshot == null ? null : snapshot.coApplicantCreditScores().get(co.getCustomerId()))).toList();
        FraudEvaluateRequest request = new FraudEvaluateRequest(
            app.getId(), app.getDealerId(), app.getDealerDetails().getBranchCode(),
            primary.getCustomerId(), primary.getTaxIdentifier(), primary.getEmail(), primary.getMobileNumber(),
            primary.getAddress() == null ? null : primary.getAddress().getPostalCode(), coApplicants,
            app.getVehicleDetails().getVin(), app.getVehicleDetails().getVerifiedBookValue(), null,
            app.getDealStructure() == null ? null : app.getDealStructure().requestedLoanAmount(),
            employment == null ? null : employment.getStatedGrossMonthlyIncome(),
            app.getIncomeVerificationResult() == null ? (employment == null ? null : employment.getVerifiedGrossMonthlyIncome())
                : app.getIncomeVerificationResult().verifiedMonthlyIncome(),
            snapshot == null ? null : snapshot.primaryCreditScore());
        FraudAssessmentResponse response = client.post().uri(manual ? "/api/v1/fraud/review" : "/api/v1/fraud/evaluate")
            .body(request).retrieve().body(FraudAssessmentResponse.class);
        if (response == null || !app.getId().equals(response.applicationId())) {
            throw new IllegalStateException("Invalid fraud assessment response for application " + app.getId());
        }
        return response;
    }

    public FraudAssessmentResponse getAssessment(String applicationId) {
        FraudAssessmentResponse response = client.get().uri("/api/v1/fraud/applications/{id}", applicationId)
            .retrieve().body(FraudAssessmentResponse.class);
        if (response == null || !applicationId.equals(response.applicationId())) {
            throw new IllegalStateException("Invalid fraud assessment response for application " + applicationId);
        }
        return response;
    }
}
