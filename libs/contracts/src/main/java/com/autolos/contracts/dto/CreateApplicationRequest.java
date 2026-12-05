package com.autolos.contracts.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateApplicationRequest(
    @NotBlank(message = "Dealer ID is mandatory") String dealerId,
    @NotNull @Valid ApplicantDto primaryApplicant,
    @Valid ApplicantDto coApplicant,
    @NotNull @Valid VehicleDto vehicle,
    @NotNull @Valid DealStructureDto dealStructure
) {}