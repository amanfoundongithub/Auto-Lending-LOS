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
        Instant declinedAt
    ) {}