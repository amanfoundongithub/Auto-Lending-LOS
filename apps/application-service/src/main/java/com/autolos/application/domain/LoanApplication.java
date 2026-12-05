package com.autolos.application.domain;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.dto.VehicleDto;
import com.autolos.contracts.enums.ApplicationStatus;
import java.time.Instant;

public class LoanApplication {

	private String id;
	private String dealerId;
	private String customerId;
	private ApplicationStatus status;
	private ApplicantDto primaryApplicant;
	private ApplicantDto coApplicant;
	private VehicleDto vehicle;
	private DealStructureDto dealStructure;
	private Instant createdAt;
	private Instant updatedAt;
	private UnderwritingSnapshot decisionSnapshot;

	public LoanApplication(String id, String dealerId, String customerId, ApplicantDto primaryApplicant,
			ApplicantDto coApplicant, VehicleDto vehicle, DealStructureDto dealStructure) {
		this.id = id;
		this.dealerId = dealerId;
		this.customerId = customerId;
		this.primaryApplicant = primaryApplicant;
		this.coApplicant = coApplicant;
		this.vehicle = vehicle;
		this.dealStructure = dealStructure;
		this.status = ApplicationStatus.DRAFT;
		this.createdAt = Instant.now();
		this.updatedAt = Instant.now();
	}

	public void submit() {
		if (this.status != ApplicationStatus.DRAFT) {
			throw new IllegalStateException("Application can only be submitted from DRAFT status");
		}
		this.status = ApplicationStatus.SUBMITTED;
		this.updatedAt = Instant.now();
	}

	// Getters
	public String getId() {
		return id;
	}

	public String getDealerId() {
		return dealerId;
	}

	public String getCustomerId() {
		return customerId;
	}

	public ApplicationStatus getStatus() {
		return status;
	}

	public ApplicantDto getPrimaryApplicant() {
		return primaryApplicant;
	}

	public ApplicantDto getCoApplicant() {
		return coApplicant;
	}

	public VehicleDto getVehicle() {
		return vehicle;
	}

	public DealStructureDto getDealStructure() {
		return dealStructure;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public UnderwritingSnapshot getDecisionSnapshot() {
    return decisionSnapshot;
}

	public void applyDecision(ApplicationStatus newStatus, UnderwritingSnapshot snapshot) {
		if (this.status != ApplicationStatus.SUBMITTED) {
			throw new IllegalStateException(
					"Application must be in SUBMITTED state before applying a decision. Current: " + this.status);
		}
		this.status = newStatus;
		this.decisionSnapshot = snapshot;
		this.updatedAt = Instant.now();
	}
}
