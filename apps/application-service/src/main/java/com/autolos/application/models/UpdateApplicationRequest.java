package com.autolos.application.models;

import com.autolos.contracts.new_deal.*;
import jakarta.validation.Valid;

import java.util.List;

public record UpdateApplicationRequest(
    DealerRecord dealer,
    @Valid ApplicantRecord primaryApplicant,
    List<@Valid ApplicantRecord> coApplicants,
    VehicleRecord vehicle,
    List<DealRecord> dealStructure,
    ConsentRecord consentRecord
) {}
