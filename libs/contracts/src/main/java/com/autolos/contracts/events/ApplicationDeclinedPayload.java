package com.autolos.contracts.events;

import com.autolos.contracts.dto.ApplicantDto;
import java.time.Instant;
import java.util.List;

public record ApplicationDeclinedPayload(
        String applicationId,
        String dealerId,
        String customerId,
        ApplicantDto primaryApplicant,
        ApplicantDto coApplicant,
        Integer primaryCreditScore,
        Integer coApplicantCreditScore,
        String creditBureauName,
        List<String> adverseReasons,
        Instant declinedAt,
        List<ApplicantDto> coApplicants,
        List<CoApplicantCreditScore> coApplicantCreditScores
    ) {
        public ApplicationDeclinedPayload {
            adverseReasons = adverseReasons == null ? List.of() : List.copyOf(adverseReasons);
            coApplicants = coApplicants == null ? List.of() : List.copyOf(coApplicants);
            coApplicantCreditScores = coApplicantCreditScores == null ? List.of() : List.copyOf(coApplicantCreditScores);
        }

        public ApplicationDeclinedPayload(
            String applicationId,
            String dealerId,
            String customerId,
            ApplicantDto primaryApplicant,
            ApplicantDto coApplicant,
            Integer primaryCreditScore,
            Integer coApplicantCreditScore,
            String creditBureauName,
            List<String> adverseReasons,
            Instant declinedAt) {
            this(applicationId, dealerId, customerId, primaryApplicant, coApplicant, primaryCreditScore,
                coApplicantCreditScore, creditBureauName, adverseReasons, declinedAt,
                coApplicant == null ? List.of() : List.of(coApplicant), List.of());
        }
    }
