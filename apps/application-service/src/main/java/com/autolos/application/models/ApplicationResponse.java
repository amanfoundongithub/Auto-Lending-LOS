package com.autolos.application.models;

import com.autolos.application.domain.SignatureRecord;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.enums.ApplicationStatus;
import java.time.Instant;
import java.util.List;

public record ApplicationResponse(
    String applicationId, 
    String dealerId, 
    String customerId, 
    ApplicationStatus status,
    ApplicantDto primaryApplicant,
    ApplicantDto coApplicant,
    VehicleDto vehicle, 
    DealStructureDto dealStructure, 
    UnderwritingSnapshot snapshot,
    List<StipulationItem> stipulations,
    CounterOfferDetails counterOffer,
    String adverseActionNoticeId,
    Instant adverseActionGeneratedAt,
    String contractId,
    String contractDocumentId,
    SignatureRecord primarySignatureRecord,
    SignatureRecord coApplicantSignatureRecord,
    String loanId,
    Instant fundedAt,
    Instant createdAt, 
    Instant updatedAt
) {}