package com.autolos.decision.client;

import com.autolos.contracts.dto.QualifyingIncomeSummary;

import java.util.Optional;

public interface IncomeServiceClient {
    Optional<QualifyingIncomeSummary> fetchQualifyingSummary(String applicationId);
}
