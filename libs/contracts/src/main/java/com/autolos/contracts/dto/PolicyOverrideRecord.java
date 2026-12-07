package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PolicyOverrideRecord(
        String underwriterId,
        String underwriterRole,
        String overrideType,    
        BigDecimal originalValue,
        BigDecimal overriddenValue,
        BigDecimal rateDiscountBps, 
        String reasonCode,          
        String justificationNotes,
        List<String> compensatingFactors,
        Instant approvedAt
    ) {}