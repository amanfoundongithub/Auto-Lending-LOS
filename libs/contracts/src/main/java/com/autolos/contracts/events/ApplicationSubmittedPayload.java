package com.autolos.contracts.events;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;
import java.time.Instant;
import java.util.List;

public record ApplicationSubmittedPayload(
	String applicationId, 
	String dealerId, 
	String customerId,
	ApplicantDto primaryApplicant, 
	ApplicantDto coApplicant, 
	VehicleDto vehicle, 
	DealStructureDto dealStructure,
	List<ApplicantDto> coApplicants,
	SubmissionApplicantDetails primaryApplicantDetails,
	List<SubmissionApplicantDetails> coApplicantDetails,
	SubmissionDealerDetails dealerDetails,
	SubmissionVehicleDetails vehicleDetails,
	List<SubmissionDealScenario> dealScenarios,
	String selectedDealScenarioId,
	SubmissionConsentDetails consentDetails,
	Instant submittedAt,
	String submittedByUserId
) {
	public ApplicationSubmittedPayload {
		coApplicants = coApplicants == null ? List.of() : List.copyOf(coApplicants);
		coApplicantDetails = coApplicantDetails == null ? List.of() : List.copyOf(coApplicantDetails);
		dealScenarios = dealScenarios == null ? List.of() : List.copyOf(dealScenarios);
	}
}
