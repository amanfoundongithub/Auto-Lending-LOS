package com.autolos.contracts.events;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;
import java.time.Instant;

public record ApplicationSubmittedEvent(
    String eventId,
    String applicationId,
    String dealerId,
    String customerId,
    ApplicantDto primaryApplicant,
    ApplicantDto coApplicant,
    VehicleDto vehicle,
    DealStructureDto dealStructure,
    Instant timestamp
) {}