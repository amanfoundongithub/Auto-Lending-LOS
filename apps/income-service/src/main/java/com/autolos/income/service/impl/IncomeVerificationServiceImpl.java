package com.autolos.income.service.impl;

import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.contracts.enums.EmploymentType;
import com.autolos.contracts.enums.IncomeAssessmentStatus;
import com.autolos.contracts.enums.IncomeVerificationMethod;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DocumentUploadedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.IncomeVerifiedPayload;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import com.autolos.income.domain.ApplicantIncomeBreakdown;
import com.autolos.income.domain.CashFlowRiskSignals;
import com.autolos.income.domain.IncomeAssessmentDocument;
import com.autolos.income.models.AnalyzeBankCashflowRequest;
import com.autolos.income.models.IncomeAssessmentResponse;
import com.autolos.income.models.VerifyPaystubRequest;
import com.autolos.income.models.VerifyTaxReturnRequest;
import com.autolos.income.repository.IncomeAssessmentRepository;
import com.autolos.income.service.CashFlowAnalysisEngine;
import com.autolos.income.service.IncomeVerificationService;
import com.autolos.income.service.PaystubCalculationEngine;
import com.autolos.income.service.TaxReturnCalculationEngine;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncomeVerificationServiceImpl implements IncomeVerificationService {

    private static final BigDecimal VARIANCE_TOLERANCE_PERCENT = new BigDecimal("10.00");

    private final IncomeAssessmentRepository assessmentRepository;
    private final PaystubCalculationEngine paystubEngine;
    private final TaxReturnCalculationEngine taxReturnEngine;
    private final CashFlowAnalysisEngine cashFlowEngine;
    private final EventPublisher eventPublisher;

    @Override
    public void initializeFromSubmission(ApplicationSubmittedPayload payload, String eventId) {
        IncomeAssessmentDocument doc = assessmentRepository.findByApplicationId(payload.applicationId())
            .orElseGet(() -> IncomeAssessmentDocument.builder()
                .assessmentId("INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .applicationId(payload.applicationId())
                .status(IncomeAssessmentStatus.PENDING)
                .verificationMethod(IncomeVerificationMethod.STATED_ONLY)
                .build());

        if (eventId != null && doc.getProcessedEventIds().contains(eventId)) {
            return; // Idempotent guard
        }

        List<ApplicantIncomeBreakdown> breakdowns = new ArrayList<>();
        BigDecimal totalStated = BigDecimal.ZERO;

        if (payload.primaryApplicantDetails() != null) {
            ApplicantIncomeBreakdown primary = toStatedBreakdown(payload.primaryApplicantDetails(), "PRIMARY");
            breakdowns.add(primary);
            totalStated = totalStated.add(primary.statedMonthlyGross());
        }

        if (payload.coApplicantDetails() != null) {
            for (SubmissionApplicantDetails co : payload.coApplicantDetails()) {
                ApplicantIncomeBreakdown coBreakdown = toStatedBreakdown(co, "CO_APPLICANT");
                breakdowns.add(coBreakdown);
                totalStated = totalStated.add(coBreakdown.statedMonthlyGross());
            }
        }

        doc.setApplicantBreakdowns(breakdowns);
        doc.setTotalStatedMonthlyIncome(totalStated);
        doc.setTotalQualifyingMonthlyIncome(totalStated);
        doc.setIncomeVariancePercent(BigDecimal.ZERO);
        if (eventId != null) {
            doc.getProcessedEventIds().add(eventId);
        }

        assessmentRepository.save(doc);
    }

    @Override
    public QualifyingIncomeSummary getQualifyingSummary(String applicationId) {
        IncomeAssessmentDocument doc = getOrThrow(applicationId);
        CashFlowRiskSignals signals = doc.getCashFlowSignals() != null
            ? doc.getCashFlowSignals()
            : CashFlowRiskSignals.empty();

        return new QualifyingIncomeSummary(
            doc.getApplicationId(),
            doc.getStatus(),
            doc.getTotalStatedMonthlyIncome(),
            doc.getTotalQualifyingMonthlyIncome(),
            doc.getIncomeVariancePercent(),
            signals.undisclosedMonthlyDebtDetected(),
            signals.nsfOverdraftCount(),
            signals.warningFlags()
        );
    }

    @Override
    public IncomeAssessmentResponse getDetailedAssessment(String applicationId) {
        return IncomeAssessmentResponse.from(getOrThrow(applicationId));
    }

    @Override
    public IncomeAssessmentResponse verifyPaystub(String applicationId, VerifyPaystubRequest req, String actorId) {
        IncomeAssessmentDocument doc = getOrCreateBlank(applicationId);
        var result = paystubEngine.calculate(req);

        BigDecimal stated = resolveExistingStated(doc, req.customerId(), result.qualifyingMonthlyTotal());
        ApplicantIncomeBreakdown updated = new ApplicantIncomeBreakdown(
            req.customerId(),
            req.applicantRole(),
            EmploymentType.SALARIED,
            stated,
            result.verifiedBaseMonthly(),
            result.verifiedVariableMonthly(),
            result.qualifyingMonthlyTotal(),
            IncomeVerificationMethod.PAYSTUB_YTD,
            result.calculationNotes()
        );

        upsertApplicantBreakdown(doc, updated);
        doc.setVerificationMethod(IncomeVerificationMethod.PAYSTUB_YTD);
        recalculateAndPublish(doc, req.applicantRole(), req.employerName(), result.verifiedBaseMonthly(), result.qualifyingMonthlyTotal(), actorId);
        return IncomeAssessmentResponse.from(doc);
    }

    @Override
    public IncomeAssessmentResponse verifyTaxReturn(String applicationId, VerifyTaxReturnRequest req, String actorId) {
        IncomeAssessmentDocument doc = getOrCreateBlank(applicationId);
        BigDecimal qualifyingMonthly = taxReturnEngine.calculateQualifyingMonthly(
            req.priorYearNetIncome(),
            req.safePriorDepreciation(),
            req.mostRecentYearNetIncome(),
            req.safeRecentDepreciation()
        );

        BigDecimal stated = resolveExistingStated(doc, req.customerId(), qualifyingMonthly);
        String note = String.format("2-year tax return (%d & %d) for %s -> qualifying %s/mo",
            req.priorTaxYear(), req.mostRecentTaxYear(), req.businessName(), qualifyingMonthly);

        ApplicantIncomeBreakdown updated = new ApplicantIncomeBreakdown(
            req.customerId(),
            req.applicantRole(),
            EmploymentType.SELF_EMPLOYED,
            stated,
            qualifyingMonthly,
            BigDecimal.ZERO,
            qualifyingMonthly,
            IncomeVerificationMethod.TAX_RETURN_2YR,
            note
        );

        upsertApplicantBreakdown(doc, updated);
        doc.setVerificationMethod(IncomeVerificationMethod.TAX_RETURN_2YR);
        recalculateAndPublish(doc, req.applicantRole(), req.businessName(), qualifyingMonthly, qualifyingMonthly, actorId);
        return IncomeAssessmentResponse.from(doc);
    }

    @Override
    public IncomeAssessmentResponse analyzeBankCashflow(String applicationId, AnalyzeBankCashflowRequest req, String actorId) {
        IncomeAssessmentDocument doc = getOrCreateBlank(applicationId);
        var result = cashFlowEngine.analyze(req);

        BigDecimal stated = resolveExistingStated(doc, req.customerId(), result.qualifyingMonthlyIncome());
        ApplicantIncomeBreakdown updated = new ApplicantIncomeBreakdown(
            req.customerId(),
            req.applicantRole(),
            EmploymentType.GIG,
            stated,
            result.qualifyingMonthlyIncome(),
            BigDecimal.ZERO,
            result.qualifyingMonthlyIncome(),
            IncomeVerificationMethod.BANK_CASHFLOW,
            result.calculationNotes()
        );

        upsertApplicantBreakdown(doc, updated);
        doc.setCashFlowSignals(result.riskSignals());
        doc.setVerificationMethod(IncomeVerificationMethod.BANK_CASHFLOW);
        recalculateAndPublish(doc, req.applicantRole(), req.bankInstitutionName(), result.qualifyingMonthlyIncome(), result.qualifyingMonthlyIncome(), actorId);
        return IncomeAssessmentResponse.from(doc);
    }

    @Override
    public void handleIncomeDocumentUploaded(String eventId, DocumentUploadedPayload payload) {
        IncomeAssessmentDocument doc = getOrCreateBlank(payload.applicationId());

        if (eventId != null && doc.getProcessedEventIds().contains(eventId)) {
            return; // Idempotent guard
        }

        if (eventId != null) {
            doc.getProcessedEventIds().add(eventId);
        }

        if (doc.getStatus() == IncomeAssessmentStatus.PENDING) {
            doc.setStatus(IncomeAssessmentStatus.REQUIRES_MANUAL_REVIEW);
        }

        assessmentRepository.save(doc);
    }

    private void recalculateAndPublish(
        IncomeAssessmentDocument doc,
        String applicantRole,
        String employerName,
        BigDecimal projectedMonthly,
        BigDecimal ytdMonthly,
        String actorId) {

        BigDecimal totalStated = doc.getApplicantBreakdowns().stream()
            .map(ApplicantIncomeBreakdown::statedMonthlyGross)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalQualifying = doc.getApplicantBreakdowns().stream()
            .map(ApplicantIncomeBreakdown::qualifyingMonthlyTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal variancePct = BigDecimal.ZERO;
        if (totalStated.compareTo(BigDecimal.ZERO) > 0) {
            variancePct = totalQualifying.subtract(totalStated)
                .divide(totalStated, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);
        }

        boolean varianceExceeded = variancePct.abs().compareTo(VARIANCE_TOLERANCE_PERCENT) > 0;
        boolean hasCashflowWarnings = doc.getCashFlowSignals() != null
            && !doc.getCashFlowSignals().warningFlags().isEmpty();

        IncomeAssessmentStatus status;
        if ("SYSTEM_OCR".equals(actorId) && !varianceExceeded && !hasCashflowWarnings) {
            status = IncomeAssessmentStatus.AUTO_VERIFIED;
        } else if (varianceExceeded || hasCashflowWarnings) {
            status = "SYSTEM_OCR".equals(actorId)
                ? IncomeAssessmentStatus.REQUIRES_MANUAL_REVIEW
                : IncomeAssessmentStatus.UW_VERIFIED;
        } else {
            status = IncomeAssessmentStatus.UW_VERIFIED;
        }

        doc.setTotalStatedMonthlyIncome(totalStated);
        doc.setTotalQualifyingMonthlyIncome(totalQualifying);
        doc.setIncomeVariancePercent(variancePct);
        doc.setStatus(status);
        doc.setVerifiedBy(actorId);

        assessmentRepository.save(doc);

        BigDecimal undisclosedDebt = doc.getCashFlowSignals() != null
            ? doc.getCashFlowSignals().undisclosedMonthlyDebtDetected()
            : BigDecimal.ZERO;

        boolean requiresManualDisposition = status == IncomeAssessmentStatus.REQUIRES_MANUAL_REVIEW || varianceExceeded;
        String verificationStatus = varianceExceeded ? "VARIANCE_EXCEEDED" : "VERIFIED";
        String dispositionAction = requiresManualDisposition ? "ROUTED_TO_MANUAL_REVIEW" : "CLEARED";
        Instant now = Instant.now();

        IncomeVerifiedPayload incomeVerifiedPayload = new IncomeVerifiedPayload(
            UUID.randomUUID().toString(),
            doc.getApplicationId(),
            applicantRole != null ? applicantRole : "PRIMARY",
            employerName,
            totalStated,
            projectedMonthly != null ? projectedMonthly : totalQualifying,
            ytdMonthly != null ? ytdMonthly : totalQualifying,
            totalQualifying,
            variancePct,
            varianceExceeded,
            verificationStatus,
            dispositionAction,
            undisclosedDebt,
            now
        );

        DomainEvent<IncomeVerifiedPayload> incomeVerificationEvent = DomainEvent.of(
            "INCOME_ASSESSMENT_COMPLETED",
            doc.getApplicationId(),
            UUID.randomUUID().toString(),
            incomeVerifiedPayload
        );
        eventPublisher.publish(incomeVerificationEvent);
    }

    private ApplicantIncomeBreakdown toStatedBreakdown(SubmissionApplicantDetails applicant, String role) {
        BigDecimal stated = applicant.employment() != null && applicant.employment().statedGrossMonthlyIncome() != null
            ? applicant.employment().statedGrossMonthlyIncome()
            : BigDecimal.ZERO;

        EmploymentType empType = resolveEmploymentType(
            applicant.employment() != null ? applicant.employment().employmentStatus() : null
        );

        return new ApplicantIncomeBreakdown(
            applicant.customerId(),
            role,
            empType,
            stated,
            stated,
            BigDecimal.ZERO,
            stated,
            IncomeVerificationMethod.STATED_ONLY,
            "Initial stated income from application submission"
        );
    }

    private EmploymentType resolveEmploymentType(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return EmploymentType.SALARIED;
        }
        try {
            return EmploymentType.valueOf(rawStatus.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return EmploymentType.SALARIED;
        }
    }

    private BigDecimal resolveExistingStated(IncomeAssessmentDocument doc, String customerId, BigDecimal fallback) {
        return doc.getApplicantBreakdowns().stream()
            .filter(b -> b.customerId().equals(customerId))
            .map(ApplicantIncomeBreakdown::statedMonthlyGross)
            .findFirst()
            .orElse(fallback);
    }

    private void upsertApplicantBreakdown(IncomeAssessmentDocument doc, ApplicantIncomeBreakdown updated) {
        List<ApplicantIncomeBreakdown> list = new ArrayList<>(doc.getApplicantBreakdowns());
        list.removeIf(b -> b.customerId().equals(updated.customerId()));
        list.add(updated);
        doc.setApplicantBreakdowns(list);
    }

    private IncomeAssessmentDocument getOrThrow(String applicationId) {
        return assessmentRepository.findByApplicationId(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("No income assessment found for application: " + applicationId));
    }

    private IncomeAssessmentDocument getOrCreateBlank(String applicationId) {
        return assessmentRepository.findByApplicationId(applicationId)
            .orElseGet(() -> IncomeAssessmentDocument.builder()
                .assessmentId("INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .applicationId(applicationId)
                .status(IncomeAssessmentStatus.PENDING)
                .verificationMethod(IncomeVerificationMethod.STATED_ONLY)
                .build());
    }
}
