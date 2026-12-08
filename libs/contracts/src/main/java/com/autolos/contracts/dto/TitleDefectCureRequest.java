package com.autolos.contracts.dto;

public record TitleDefectCureRequest(
        String loanId,
        String curedByOperator,
        String resubmissionTrackingNumber,
        String notes
) {}