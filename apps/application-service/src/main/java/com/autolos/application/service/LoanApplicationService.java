package com.autolos.application.service;

import com.autolos.application.domain.LoanApplication;
import com.autolos.contracts.dto.ApplicationResponse;
import com.autolos.contracts.dto.CreateApplicationRequest;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class LoanApplicationService {

	// Concurrent in-memory store before plugging persistence
	private final Map<String, LoanApplication> applicationStore = new ConcurrentHashMap<>();

	public ApplicationResponse createDraft(CreateApplicationRequest request) {
		String appId = "APP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
		String customerId = request.primaryApplicant().customerId() != null
				? request.primaryApplicant().customerId()
				: "CUST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

		LoanApplication app = new LoanApplication(appId, request.dealerId(), customerId, request.primaryApplicant(),
				request.coApplicant(), request.vehicle(), request.dealStructure());

		applicationStore.put(appId, app);
		return toResponse(app);
	}

	public ApplicationResponse submit(String applicationId) {
		LoanApplication app = applicationStore.get(applicationId);
		if (app == null) {
			throw new IllegalArgumentException("Application not found: " + applicationId);
		}

		app.submit();
		return toResponse(app);
	}

	public Optional<ApplicationResponse> getById(String applicationId) {
		return Optional.ofNullable(applicationStore.get(applicationId)).map(this::toResponse);
	}

	private ApplicationResponse toResponse(LoanApplication app) {
		return new ApplicationResponse(app.getId(), app.getDealerId(), app.getCustomerId(), app.getStatus(),
				app.getVehicle(), app.getDealStructure(), app.getCreatedAt(), app.getUpdatedAt());
	}
}
