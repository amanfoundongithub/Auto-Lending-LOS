package com.autolos.application.models;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateApplicationRequest(

    @NotBlank(message = "Dealer ID is mandatory") 
    String dealerId,

	@NotNull 
    @Valid 
    ApplicantDto primaryApplicant, 
    
    @Valid 
    ApplicantDto coApplicant,

	@NotNull 
    @Valid VehicleDto vehicle, 

    @NotNull 
    @Valid DealStructureDto dealStructure

) {}
