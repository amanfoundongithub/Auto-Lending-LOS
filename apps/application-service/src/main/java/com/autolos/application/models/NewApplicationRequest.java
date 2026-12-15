package com.autolos.application.models;

import com.autolos.contracts.new_deal.*;

import java.util.List;

public record NewApplicationRequest(
    DealerRecord dealer,
    ApplicantRecord primaryApplicant,
    List<ApplicantRecord> coApplicants,
    VehicleRecord vehicle,
    List<DealRecord> dealStructure,
    ConsentRecord consentRecord
) {}
