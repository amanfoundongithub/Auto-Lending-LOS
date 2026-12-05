package com.autolos.contracts.events;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;

public record ApplicationSubmittedPayload(
    String applicationId,
    String dealerId,
    String customerId,
    ApplicantDto primaryApplicant,
    ApplicantDto coApplicant,
    VehicleDto vehicle,
    DealStructureDto dealStructure
) {}