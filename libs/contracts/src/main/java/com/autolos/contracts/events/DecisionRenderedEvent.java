package com.autolos.contracts.events;

import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.CreditTier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DecisionRenderedEvent(
    String eventId,
    String applicationId,
    ApplicationStatus decisionStatus,
    CreditTier creditTier,
    Integer creditScore,
    BigDecimal approvedAmount,
    BigDecimal buyRate,
    BigDecimal contractApr,
    BigDecimal ltvRatio,
    BigDecimal dtiRatio,
    BigDecimal ptiRatio,
    List<String> requiredStipulations,
    List<String> adverseActionReasons,
    Instant timestamp
) {}