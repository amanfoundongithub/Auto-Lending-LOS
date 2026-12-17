package com.autolos.contracts.dto;

import com.autolos.contracts.enums.FraudDisposition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ResolveFraudCaseRequest(
    @NotNull FraudDisposition resolution,
    @NotBlank String analystNotes,
    boolean blacklistEntity
) {}
