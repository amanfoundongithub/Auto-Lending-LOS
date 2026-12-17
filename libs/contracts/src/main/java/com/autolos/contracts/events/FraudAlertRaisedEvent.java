package com.autolos.contracts.events;

import com.autolos.contracts.enums.FraudRiskLevel;

import java.time.Instant;
import java.util.List;

public record FraudAlertRaisedEvent(
    String eventId,
    String applicationId,
    String caseId,
    String dealerId,
    int fraudScore,
    FraudRiskLevel riskLevel,
    List<String> triggeredRuleCodes,
    boolean fundingBlocked,
    Instant occurredAt
) {}
