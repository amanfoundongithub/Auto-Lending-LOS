package com.autolos.contracts.dto;

import java.time.Instant;
import java.util.List;

public record ComplianceCheckResult(
        boolean passed,
        boolean ofacSanctionHit,
        String ofacHitDetails,
        boolean ssnDeceasedRecord,
        boolean ssnIssuedPriorToDob,
        boolean addressMismatch,
        boolean highRiskAddress,
        List<String> requiredMitigatingStipulations,
        List<String> complianceDisqualifications,
        Instant screenedAt
    ) {}