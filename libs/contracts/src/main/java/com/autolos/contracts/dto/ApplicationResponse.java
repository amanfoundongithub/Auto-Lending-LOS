package com.autolos.contracts.dto;

import com.autolos.contracts.enums.ApplicationStatus;
import java.time.Instant;

public record ApplicationResponse(
    String applicationId,
    String dealerId,
    String customerId,
    ApplicationStatus status,
    VehicleDto vehicle,
    DealStructureDto dealStructure,
    Instant createdAt,
    Instant updatedAt
) {}