package com.autolos.application.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record UnderwritingSnapshot(
        String decisionStatus,
        String creditTier,
        Integer creditScore,
        BigDecimal approvedAmount,
        BigDecimal buyRate,
        BigDecimal contractApr,
        BigDecimal ltvRatio,
        BigDecimal dtiRatio,
        BigDecimal ptiRatio,
        List<String> requiredStipulations,
        List<String> adverseActionReasons,
        Instant decidedAt
) {}