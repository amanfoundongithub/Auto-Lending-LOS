package com.autolos.application.service;

import com.autolos.application.domain.LoanApplication;
import com.autolos.contracts.dto.ApplicationResponse;
import com.autolos.contracts.dto.CreateApplicationRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class LoanApplicationService {

	private final Map<String, LoanApplication> applicationStore = new ConcurrentHashMap<>();
	private final EventPublisher eventPublisher;

	public LoanApplicationService(EventPublisher eventPublisher) {
		this.eventPublisher = eventPublisher;
	}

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

		// 1. Create clean payload
		ApplicationSubmittedPayload payload = new ApplicationSubmittedPayload(app.getId(), app.getDealerId(),
				app.getCustomerId(), app.getPrimaryApplicant(), app.getCoApplicant(), app.getVehicle(),
				app.getDealStructure());

		// 2. Wrap in standardized DomainEvent<T> envelope
		String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
		DomainEvent<ApplicationSubmittedPayload> event = DomainEvent.of("APPLICATION_SUBMITTED", app.getId(),
				correlationId, payload);

		// 3. Publish
		eventPublisher.publish(event);

		return toResponse(app);
	}

	public Optional<ApplicationResponse> getById(String applicationId) {
		return Optional.ofNullable(applicationStore.get(applicationId)).map(this::toResponse);
	}

	private ApplicationResponse toResponse(LoanApplication app) {
		return new ApplicationResponse(app.getId(), app.getDealerId(), app.getCustomerId(), app.getStatus(),
				app.getVehicle(), app.getDealStructure(), app.getCreatedAt(), app.getUpdatedAt());
	}

	public void updateDecision(String applicationId, ApplicationStatus decisionStatus) {
    LoanApplication app = applicationStore.get(applicationId);
    if (app == null) {
        throw new IllegalArgumentException("Application not found: " + applicationId);
    }
    app.applyDecision(decisionStatus);
}
}
