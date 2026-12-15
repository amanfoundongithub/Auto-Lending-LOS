package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record CustomerExposureResponse(
    String customerId,
    String customerStatus,
    String kycOverallStatus,
    String ofacSanctionsStatus,
    boolean anyLinkedMemberSanctioned,
    int directActiveLoanCount,
    BigDecimal directActiveExposure,
    int linkedActiveLoanCount,
    BigDecimal linkedHouseholdExposure,
    BigDecimal totalHouseholdExposure
) {}
