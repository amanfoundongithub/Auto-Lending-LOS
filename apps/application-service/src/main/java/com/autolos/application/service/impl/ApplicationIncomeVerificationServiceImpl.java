package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationIncomeVerificationService;
import com.autolos.application.service.IncomeVerificationCalculator;
import com.autolos.contracts.dto.CapacityRecalculationRequest;
import com.autolos.contracts.dto.CapacityRecalculationResponse;
import com.autolos.contracts.dto.IncomeVerificationResult;
import com.autolos.contracts.dto.PaystubVerificationRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ApplicationIncomeVerificationServiceImpl implements ApplicationIncomeVerificationService {

    private final ApplicationRepository repository;
    private final IncomeVerificationCalculator incomeCalculator;
    private final ApplicationContractService contractService;
    private final ApplicationMapper mapper;
    @Qualifier("decisionClient")
    private final RestClient decisionClient;

    public ApplicationIncomeVerificationServiceImpl(
        ApplicationRepository repository,
        IncomeVerificationCalculator incomeCalculator,
        ApplicationContractService contractService,
        ApplicationMapper mapper,
        @Qualifier("decisionClient") RestClient decisionClient
    ) {
        this.repository = repository;
        this.incomeCalculator = incomeCalculator;
        this.contractService = contractService;
        this.mapper = mapper;
        this.decisionClient = decisionClient;
    }

    @Override
    public ApplicationResponse verifyPaystubIncome(String applicationId, PaystubVerificationRequest request) {
        ApplicationDocument application = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        BigDecimal statedMonthly = monthlyIncome(application.getPrimaryApplicant());
        if ("CO_APPLICANT".equalsIgnoreCase(request.applicantType()) && application.getCoApplicant() != null) {
            statedMonthly = application.getCoApplicant().monthlyGrossIncome();
        }

        IncomeVerificationResult result = incomeCalculator.calculate(statedMonthly, request);
        application.setIncomeVerificationResult(result);

        String stipCode = "PROOF_OF_INCOME_RECENT_PAYSTUB";
        List<StipulationItem> stipulations = application.getStipulations() == null
            ? new ArrayList<>() : application.getStipulations();
        StipulationItem incomeStipulation = stipulations.stream()
            .filter(item -> item.getStipulationCode().equalsIgnoreCase(stipCode))
            .findFirst()
            .orElse(null);

        if (incomeStipulation == null) {
            incomeStipulation = new StipulationItem(stipCode);
            stipulations.add(incomeStipulation);
            application.setStipulations(stipulations);
        }

        if (request.documentId() != null && !request.documentId().isBlank()) {
            incomeStipulation.attachDocument(request.documentId());
        }

        if (!result.toleranceExceeded()) {
            incomeStipulation.verify("AUTO_INCOME_CALCULATOR", "notes");
            log.info("[INCOME VERIFIED] AppId='{}', Stated='${}', Verified='${}', Variance='{}%' -> Stipulation CLEARED",
                applicationId, statedMonthly, result.verifiedMonthlyIncome(), result.variancePercentage());

            if (application.areAllStipulationsCleared() && application.getStatus() == ApplicationStatus.STIPULATIONS_PENDING) {
                application.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
                contractService.publishReadyForContract(application);
            }
        } else {
            log.warn("[INCOME VARIANCE EXCEEDED] AppId='{}', Stated='${}', Verified='${}', Shortfall='{}%' -> Recalculating Capacity",
                applicationId, statedMonthly, result.verifiedMonthlyIncome(), result.variancePercentage());

            BigDecimal revisedHouseholdGross = result.verifiedMonthlyIncome();
            if (application.hasCoApplicant() && !"CO_APPLICANT".equalsIgnoreCase(request.applicantType())) {
                BigDecimal coIncome = application.getCoApplicant().monthlyGrossIncome();
                revisedHouseholdGross = revisedHouseholdGross.add(coIncome == null ? BigDecimal.ZERO : coIncome);
            }

            BigDecimal housing = application.getPrimaryApplicant().getMonthlyHousingPayment();
            BigDecimal contractPayment = application.getSnapshot() != null
                && application.getSnapshot().dealerReserve() != null
                ? application.getSnapshot().dealerReserve().contractMonthlyPayment() : BigDecimal.ZERO;
            CapacityRecalculationRequest requestBody = new CapacityRecalculationRequest(
                revisedHouseholdGross, housing, BigDecimal.ZERO, BigDecimal.ZERO, contractPayment);

            CapacityRecalculationResponse response = decisionClient.post()
                .uri("/api/v1/decisions/recalculate-capacity")
                .body(requestBody)
                .retrieve()
                .body(CapacityRecalculationResponse.class);

            if (response != null) {
                UnderwritingSnapshot old = application.getSnapshot();
                UnderwritingSnapshot updated = new UnderwritingSnapshot(
                    old.decisionStatus(), old.creditTier(), old.creditScore(), old.primaryCreditScore(),
                    old.coApplicantCreditScore(), old.approvedAmount(), old.buyRate(), old.contractApr(),
                    old.ltvRatio(), response.revisedDti(), response.revisedPti(), old.requiredStipulations(),
                    List.of("INCOME_VARIANCE_SHORTFALL: Stated $" + statedMonthly + " vs Verified $"
                        + result.verifiedMonthlyIncome() + " (Variance: " + result.variancePercentage() + "%)"),
                    old.counterOffer(), old.dealerReserve(), old.complianceCheckResult(), Instant.now(),
                    old.evaluatedScenarioId(), old.coApplicantCreditScores(), old.coApplicantCreditScoreDetails());
                application.setSnapshot(updated);

                if (response.borderlineDtiExceeded() || response.hardDtiExceeded()) {
                    application.setStatus(ApplicationStatus.PENDING_MANUAL_REVIEW);
                    log.warn("[AUTO-ROUTED MANUAL REVIEW] AppId='{}' -> New DTI='{}%' breaches tolerance, transited to PENDING_MANUAL_REVIEW",
                        applicationId, response.revisedDti());
                }
            }
        }

        application.setUpdatedAt(Instant.now());
        return mapper.toResponse(repository.save(application));
    }

    private BigDecimal monthlyIncome(ApplicantDetails applicant) {
        if (applicant == null || applicant.getEmployment() == null) return BigDecimal.ZERO;
        BigDecimal stated = applicant.getEmployment().getStatedGrossMonthlyIncome();
        BigDecimal other = applicant.getEmployment().getOtherMonthlyIncome();
        return (stated == null ? BigDecimal.ZERO : stated).add(other == null ? BigDecimal.ZERO : other);
    }
}
