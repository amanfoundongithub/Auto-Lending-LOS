package com.autolos.application.service;

import com.autolos.application.domain.LoanApplication;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.contracts.dto.ApplicationResponse;
import com.autolos.contracts.dto.CreateApplicationRequest;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;

import java.time.Instant;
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

        LoanApplication app = new LoanApplication(
                appId,
                request.dealerId(),
                customerId,
                request.primaryApplicant(),
                request.coApplicant(),
                request.vehicle(),
                request.dealStructure());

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
        ApplicationSubmittedPayload payload = new ApplicationSubmittedPayload(
                app.getId(),
                app.getDealerId(),
                app.getCustomerId(),
                app.getPrimaryApplicant(),
                app.getCoApplicant(),
                app.getVehicle(),
                app.getDealStructure());

        // 2. Wrap in standardized DomainEvent<T> envelope
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationSubmittedPayload> event = DomainEvent.of(
                "APPLICATION_SUBMITTED",
                app.getId(),
                correlationId,
                payload);

        // 3. Publish to RabbitMQ exchange
        eventPublisher.publish(event);

        return toResponse(app);
    }

    public Optional<ApplicationResponse> getById(String applicationId) {
        return Optional.ofNullable(applicationStore.get(applicationId)).map(this::toResponse);
    }

    public void updateDecision(String applicationId, DecisionRenderedPayload payload) {
        LoanApplication app = applicationStore.get(applicationId);
        if (app == null) {
            throw new IllegalArgumentException("Application not found: " + applicationId);
        }

        UnderwritingSnapshot snapshot = new UnderwritingSnapshot(
                payload.decisionStatus() != null ? payload.decisionStatus().name() : null,
                payload.creditTier() != null ? payload.creditTier().name() : null,
                payload.creditScore(),
                payload.approvedAmount(),
                payload.buyRate(),
                payload.contractApr(),
                payload.ltvRatio(),
                payload.dtiRatio(),
                payload.ptiRatio(),
                payload.requiredStipulations(),
                payload.adverseActionReasons(),
                Instant.now());

        app.applyDecision(payload.decisionStatus(), snapshot);
    }

    private ApplicationResponse toResponse(LoanApplication app) {
        return new ApplicationResponse(
                app.getId(),
                app.getDealerId(),
                app.getCustomerId(),
                app.getStatus(),
                app.getVehicle(),
                app.getDealStructure(),
                app.getCreatedAt(),
                app.getUpdatedAt());
    }
}