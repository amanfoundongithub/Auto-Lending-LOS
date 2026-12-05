package com.autolos.application.models;

import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.enums.ApplicationStatus;
import java.time.Instant;

public record ApplicationResponse(
    String applicationId, 
    String dealerId, 
    String customerId, 
    ApplicationStatus status,
	VehicleDto vehicle, 
    DealStructureDto dealStructure, 
    UnderwritingSnapshot snapshot,
    Instant createdAt, 
    Instant updatedAt
) {}
