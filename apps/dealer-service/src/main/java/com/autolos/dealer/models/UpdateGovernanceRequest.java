package com.autolos.dealer.models;

import com.autolos.contracts.enums.DealerTier;
import com.autolos.contracts.enums.DealerStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateGovernanceRequest(
    DealerStatus newStatus,              // Optional: ACTIVE, PROBATION, SUSPENDED, TERMINATED
    DealerTier newTier,                  // Optional: PLATINUM, GOLD, STANDARD, RESTRICTED
    boolean resetTermsToTierDefaults,    // If true and newTier != null, overwrites custom program terms

    @NotBlank @Size(min = 10, max = 500, message = "Audit reason must be between 10 and 500 characters")
    String auditReason
) {}
