package com.autolos.customer.model;

import jakarta.validation.constraints.NotBlank;

public record MergeCustomersRequest(
    @NotBlank String survivingCustomerId,
    @NotBlank String duplicateCustomerId,
    @NotBlank String auditReason
) {}
