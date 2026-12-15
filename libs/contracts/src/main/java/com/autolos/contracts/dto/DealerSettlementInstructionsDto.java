package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record DealerSettlementInstructionsDto(
        String dealerId,
        String beneficiaryLegalName,
        String bankName,
        String accountVaultToken,
        String routingOrIfscCode,
        BigDecimal holdbackReservePercent,
        BigDecimal epoClawbackBalance
) {}
