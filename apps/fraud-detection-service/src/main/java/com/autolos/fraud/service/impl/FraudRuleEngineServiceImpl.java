package com.autolos.fraud.service.impl;

import com.autolos.contracts.dto.*;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.enums.FraudRecommendedAction;
import com.autolos.contracts.enums.FraudRiskLevel;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FraudAlertRaisedEvent;
import com.autolos.contracts.events.FraudCaseResolvedEvent;
import com.autolos.fraud.domain.FraudAssessmentDocument;
import com.autolos.fraud.domain.FraudCaseDocument;
import com.autolos.fraud.domain.VelocityFingerprintDocument;
import com.autolos.fraud.repository.FraudAssessmentRepository;
import com.autolos.fraud.repository.FraudCaseRepository;
import com.autolos.fraud.repository.VelocityFingerprintRepository;
import com.autolos.fraud.service.FraudRuleEngineService;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FraudRuleEngineServiceImpl implements FraudRuleEngineService {

    private final FraudAssessmentRepository assessmentRepository;
    private final VelocityFingerprintRepository fingerprintRepository;
    private final FraudCaseRepository caseRepository;
    private final EventPublisher eventPublisher;

    @Value("${fraud.thresholds.hold-score:45}")
    private int holdScoreThreshold;

    @Value("${fraud.thresholds.auto-decline-score:80}")
    private int autoDeclineScoreThreshold;

    @Value("${fraud.thresholds.powerbooking-variance-pct:10.0}")
    private double powerBookingVariancePct;

    @Override
    public FraudAssessmentResponse evaluate(FraudEvaluateRequest req) {
        return evaluate(req, false);
    }

    @Override
    public FraudAssessmentResponse requestReview(FraudEvaluateRequest req) {
        return evaluate(req, true);
    }

    private FraudAssessmentResponse evaluate(FraudEvaluateRequest req, boolean manualReview) {
        var existing = assessmentRepository.findByApplicationId(req.applicationId());
        if (existing.isPresent() && existing.get().getDisposition() == FraudDisposition.INVESTIGATING) {
            publishAlert(existing.get());
            return toResponse(existing.get());
        }
        if (existing.isPresent() && existing.get().getDisposition() == FraudDisposition.CONFIRMED_FRAUD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fraud has already been confirmed");
        }
        List<FraudSignalDto> signals = new ArrayList<>();
        List<CoApplicantFraudInput> coApplicants = req.coApplicants() != null ? req.coApplicants() : List.of();
        Instant windowStart = Instant.now().minus(30, ChronoUnit.DAYS);

        // 1. Duplicate Tax ID check across primary & co-applicants
        Set<String> seenTaxIds = new HashSet<>();
        seenTaxIds.add(normalize(req.primaryTaxId()));
        for (CoApplicantFraudInput co : coApplicants) {
            String coTax = normalize(co.taxId());
            if (!seenTaxIds.add(coTax)) {
                signals.add(new FraudSignalDto(
                    "DUPLICATE_PARTY_TAX_ID",
                    "IDENTITY",
                    50,
                    "Duplicate Tax ID detected across parties on application " + req.applicationId()
                ));
            }
        }

        // 2. Power Booking check (inflated book value vs factory base)
        if (req.submittedBookValue() != null && req.factoryBaseBookValue() != null
            && req.factoryBaseBookValue().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal diff = req.submittedBookValue().subtract(req.factoryBaseBookValue());
            double pct = diff.multiply(BigDecimal.valueOf(100))
                .divide(req.factoryBaseBookValue(), 2, RoundingMode.HALF_UP)
                .doubleValue();
            if (pct > powerBookingVariancePct) {
                signals.add(new FraudSignalDto(
                    "POWERBOOKING_VARIANCE",
                    "POWERBOOKING",
                    35,
                    String.format("Submitted book value exceeds factory base by %.2f%%", pct)
                ));
            }
        }

        // 3. Income anomaly check (stated vs verified > 25% higher)
        checkIncomeAnomaly("PRIMARY", req.statedMonthlyIncome(), req.verifiedMonthlyIncome(), signals);
        for (CoApplicantFraudInput co : coApplicants) {
            checkIncomeAnomaly("CO_APPLICANT(" + co.customerId() + ")",
                co.statedMonthlyIncome(), co.verifiedMonthlyIncome(), signals);
        }

        // 4. Straw-borrower heuristic (low-score primary + high-score co-applicant in different postal code)
        if (req.creditScore() != null && req.creditScore() < 580 && req.primaryPostalCode() != null) {
            String primaryZip = normalize(req.primaryPostalCode());
            for (CoApplicantFraudInput co : coApplicants) {
                if (co.creditScore() != null && co.creditScore() >= 740
                    && co.postalCode() != null && !normalize(co.postalCode()).equals(primaryZip)) {
                    signals.add(new FraudSignalDto(
                        "STRAW_BORROWER_PROFILE",
                        "STRAW_BORROWER",
                        25,
                        "Low-score primary applicant paired with high-score co-applicant (" + co.customerId() + ") at a different postal code"
                    ));
                }
            }
        }

        // 5. Velocity fingerprinting (VIN, Primary, and every Co-Applicant)
        checkAndRecordVelocity("VIN", req.vin(), "COLLATERAL", req.applicationId(), req.dealerId(), windowStart, 30,
            "VIN_MULTI_APP_VELOCITY", "VIN appeared on multiple distinct applications within 30 days", signals);

        checkAndRecordVelocity("SSN", req.primaryTaxId(), "PRIMARY", req.applicationId(), req.dealerId(), windowStart, 30,
            "PRIMARY_SSN_VELOCITY", "Primary Tax ID appeared on multiple distinct applications within 30 days", signals);
        checkAndRecordVelocity("PHONE", req.primaryPhone(), "PRIMARY", req.applicationId(), req.dealerId(), windowStart, 20,
            "PRIMARY_PHONE_VELOCITY", "Primary phone number shared across multiple applications within 30 days", signals);
        checkAndRecordVelocity("EMAIL", req.primaryEmail(), "PRIMARY", req.applicationId(), req.dealerId(), windowStart, 20,
            "PRIMARY_EMAIL_VELOCITY", "Primary email shared across multiple applications within 30 days", signals);

        for (CoApplicantFraudInput co : coApplicants) {
            checkAndRecordVelocity("SSN", co.taxId(), "CO_APPLICANT", req.applicationId(), req.dealerId(), windowStart, 35,
                "CO_APPLICANT_VELOCITY_RING", "Co-applicant Tax ID (" + co.customerId() + ") appeared on multiple applications within 30 days", signals);
            checkAndRecordVelocity("PHONE", co.phone(), "CO_APPLICANT", req.applicationId(), req.dealerId(), windowStart, 20,
                "CO_APPLICANT_PHONE_VELOCITY", "Co-applicant phone shared across multiple applications within 30 days", signals);
            checkAndRecordVelocity("EMAIL", co.email(), "CO_APPLICANT", req.applicationId(), req.dealerId(), windowStart, 20,
                "CO_APPLICANT_EMAIL_VELOCITY", "Co-applicant email shared across multiple applications within 30 days", signals);
        }

        int totalScore = Math.min(100, signals.stream().mapToInt(FraudSignalDto::scoreContribution).sum());
        FraudRiskLevel riskLevel = resolveRiskLevel(totalScore);
        FraudRecommendedAction action = resolveAction(totalScore);
        if (manualReview && action == FraudRecommendedAction.PROCEED) {
            action = FraudRecommendedAction.HOLD_FOR_INVESTIGATION;
        }
        boolean fundingBlocked = action != FraudRecommendedAction.PROCEED;
        FraudDisposition disposition = fundingBlocked ? FraudDisposition.INVESTIGATING : FraudDisposition.CLEAR;

        String caseId = null;
        if (fundingBlocked) {
            FraudCaseDocument fraudCase = caseRepository.findByApplicationId(req.applicationId())
                .orElseGet(() -> FraudCaseDocument.builder()
                    .caseId("FRD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .applicationId(req.applicationId())
                    .dealerId(req.dealerId())
                    .build());
            fraudCase.setFraudScore(totalScore);
            fraudCase.setStatus(FraudDisposition.INVESTIGATING);
            fraudCase.setSignals(signals);
            fraudCase.setResolvedAt(null);
            fraudCase.setResolvedByUserId(null);
            fraudCase.setAnalystNotes(null);
            fraudCase.setEntityBlacklisted(false);
            caseId = caseRepository.save(fraudCase).getCaseId();
        }

        FraudAssessmentDocument assessment = assessmentRepository.findByApplicationId(req.applicationId())
            .orElseGet(() -> FraudAssessmentDocument.builder()
                .assessmentId("FAS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .applicationId(req.applicationId())
                .build());

        assessment.setDealerId(req.dealerId());
        assessment.setRooftopId(req.rooftopId());
        assessment.setPrimaryCustomerId(req.primaryCustomerId());
        assessment.setFraudScore(totalScore);
        assessment.setRiskLevel(riskLevel);
        assessment.setRecommendedAction(action);
        assessment.setDisposition(disposition);
        assessment.setFundingBlocked(fundingBlocked);
        assessment.setTriggeredSignals(signals);
        assessment.setCaseId(caseId);

        FraudAssessmentDocument saved = assessmentRepository.save(assessment);

        if (saved.isFundingBlocked()) {
            publishAlert(saved);
        }

        return toResponse(saved);
    }

    private void publishAlert(FraudAssessmentDocument saved) {
        FraudAlertRaisedEvent payload = new FraudAlertRaisedEvent(
                saved.getApplicationId(),
                saved.getCaseId(),
                saved.getDealerId(),
                saved.getFraudScore(),
                saved.getRiskLevel(),
                saved.getTriggeredSignals().stream().map(FraudSignalDto::ruleCode).toList(),
                saved.isFundingBlocked(),
                Instant.now()
            );
        eventPublisher.publish(new DomainEvent<>(
                UUID.randomUUID().toString(),
                "FRAUD_ALERT_RAISED",
                saved.getApplicationId(),
                MDC.get(CorrelationIdFilter.MDC_KEY),
                Instant.now(),
                payload
            ));
    }

    @Override
    public FraudAssessmentResponse getByApplicationId(String applicationId) {
        return assessmentRepository.findByApplicationId(applicationId)
            .map(this::toResponse)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "No fraud assessment found for application: " + applicationId));
    }

    @Override
    public List<FraudCaseDocument> listCases(FraudDisposition status) {
        return status != null
            ? caseRepository.findAllByStatusOrderByCreatedAtDesc(status)
            : caseRepository.findAll();
    }

    @Override
    public FraudAssessmentResponse resolveCase(String caseId, ResolveFraudCaseRequest request, String analystUserId) {
        if (request.resolution() != FraudDisposition.FALSE_POSITIVE
            && request.resolution() != FraudDisposition.CONFIRMED_FRAUD) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Resolution must be FALSE_POSITIVE or CONFIRMED_FRAUD");
        }

        FraudCaseDocument fraudCase = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fraud case not found: " + caseId));

        if (fraudCase.getStatus() != FraudDisposition.INVESTIGATING
            && fraudCase.getStatus() != request.resolution()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fraud case has already been resolved");
        }
        fraudCase.setStatus(request.resolution());
        fraudCase.setAnalystNotes(request.analystNotes());
        fraudCase.setEntityBlacklisted(request.blacklistEntity());
        fraudCase.setResolvedByUserId(analystUserId);
        fraudCase.setResolvedAt(Instant.now());
        caseRepository.save(fraudCase);

        FraudAssessmentDocument assessment = assessmentRepository.findByApplicationId(fraudCase.getApplicationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Associated fraud assessment not found for application: " + fraudCase.getApplicationId()));

        assessment.setDisposition(request.resolution());
        assessment.setFundingBlocked(request.resolution() == FraudDisposition.CONFIRMED_FRAUD);
        assessment.setRecommendedAction(request.resolution() == FraudDisposition.CONFIRMED_FRAUD
            ? FraudRecommendedAction.AUTO_DECLINE
            : FraudRecommendedAction.PROCEED);

        FraudAssessmentDocument saved = assessmentRepository.save(assessment);
        String eventType = fraudCase.getStatus() == FraudDisposition.CONFIRMED_FRAUD
            ? "FRAUD_CONFIRMED"
            : "FRAUD_HOLD_CLEARED";

        FraudCaseResolvedEvent payload = new FraudCaseResolvedEvent(
            fraudCase.getApplicationId(),
            fraudCase.getCaseId(),
            fraudCase.getStatus(),
            saved.isFundingBlocked(),
            fraudCase.isEntityBlacklisted(),
            fraudCase.getResolvedByUserId(),
            Instant.now()
        );
        eventPublisher.publish(new DomainEvent<>(
            UUID.randomUUID().toString(),
            eventType,
            saved.getApplicationId(),
            MDC.get(CorrelationIdFilter.MDC_KEY),
            Instant.now(),
            payload
        ));

        return toResponse(assessmentRepository.save(assessment));
    }

    private void checkAndRecordVelocity(
        String type,
        String rawValue,
        String partyRole,
        String applicationId,
        String dealerId,
        Instant windowStart,
        int scoreContribution,
        String ruleCode,
        String description,
        List<FraudSignalDto> signals) {

        if (rawValue == null || rawValue.isBlank()) {
            return;
        }
        String hash = sha256(normalize(rawValue));
        List<VelocityFingerprintDocument> priorHits = fingerprintRepository
            .findAllByAttributeTypeAndAttributeHashAndRecordedAtAfter(type, hash, windowStart);

        long distinctOtherApps = priorHits.stream()
            .map(VelocityFingerprintDocument::getApplicationId)
            .filter(id -> !id.equals(applicationId))
            .distinct()
            .count();

        if (distinctOtherApps >= 1) {
            signals.add(new FraudSignalDto(
                ruleCode,
                "VELOCITY",
                scoreContribution,
                description + " (" + distinctOtherApps + " prior app(s))"
            ));
        }

        fingerprintRepository.save(VelocityFingerprintDocument.builder()
            .attributeType(type)
            .attributeHash(hash)
            .partyRole(partyRole)
            .applicationId(applicationId)
            .dealerId(dealerId)
            .recordedAt(Instant.now())
            .build());
    }

    private FraudRiskLevel resolveRiskLevel(int score) {
        if (score >= autoDeclineScoreThreshold) return FraudRiskLevel.CRITICAL;
        if (score >= holdScoreThreshold) return FraudRiskLevel.HIGH;
        if (score >= 25) return FraudRiskLevel.MEDIUM;
        return FraudRiskLevel.LOW;
    }

    private FraudRecommendedAction resolveAction(int score) {
        if (score >= autoDeclineScoreThreshold) return FraudRecommendedAction.AUTO_DECLINE;
        if (score >= holdScoreThreshold) return FraudRecommendedAction.HOLD_FOR_INVESTIGATION;
        return FraudRecommendedAction.PROCEED;
    }

    private String normalize(String input) {
        return input.trim().toLowerCase().replaceAll("[^a-z0-9@.]", "");
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private FraudAssessmentResponse toResponse(FraudAssessmentDocument doc) {
        return new FraudAssessmentResponse(
            doc.getAssessmentId(),
            doc.getApplicationId(),
            doc.getFraudScore(),
            doc.getRiskLevel(),
            doc.getRecommendedAction(),
            doc.getDisposition(),
            doc.isFundingBlocked(),
            doc.getTriggeredSignals(),
            doc.getCaseId(),
            doc.getUpdatedAt() != null ? doc.getUpdatedAt() : doc.getCreatedAt()
        );
    }

    private void checkIncomeAnomaly(String partyLabel, BigDecimal stated, BigDecimal verified, List<FraudSignalDto> signals) {
        if (stated != null && verified != null && verified.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal diff = stated.subtract(verified);
            if (diff.compareTo(BigDecimal.ZERO) > 0) {
                double pct = diff.multiply(BigDecimal.valueOf(100))
                    .divide(verified, 2, RoundingMode.HALF_UP)
                    .doubleValue();
                if (pct > 25.0) {
                    signals.add(new FraudSignalDto(
                        "INCOME_INFLATION_ANOMALY",
                        "INCOME_ANOMALY",
                        25,
                        String.format("%s stated income exceeds verified income by %.2f%%", partyLabel, pct)
                    ));
                }
            }
        }
    }
}
