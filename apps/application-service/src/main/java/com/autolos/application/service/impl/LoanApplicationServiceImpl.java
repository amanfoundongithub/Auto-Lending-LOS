package com.autolos.application.service.impl;

import java.util.concurrent.ConcurrentHashMap;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.autolos.application.domain.LoanApplication;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.messaging.EventPublisher;

@Service 
public class LoanApplicationServiceImpl implements LoanApplicationService {

    // TODO: Temporary refuge for applications, will migrate to MongoDB
    private final Map<String, LoanApplication> applicationStore = new ConcurrentHashMap<>();
    private final EventPublisher eventPublisher;

    public LoanApplicationServiceImpl(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override 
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

    @Override 
    public ApplicationResponse submit(String applicationId) {

        LoanApplication app = applicationStore.get(applicationId);
        if (app == null) {
            throw new IllegalArgumentException("Application not found: " + applicationId);
        }
        app.submit();

        ApplicationSubmittedPayload payload = new ApplicationSubmittedPayload(
                app.getId(),
                app.getDealerId(),
                app.getCustomerId(),
                app.getPrimaryApplicant(),
                app.getCoApplicant(),
                app.getVehicle(),
                app.getDealStructure());

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationSubmittedPayload> event = DomainEvent.of(
                "APPLICATION_SUBMITTED",
                app.getId(),
                correlationId,
                payload);
        eventPublisher.publish(event);

        return toResponse(app);
    }

    @Override
    public Optional<ApplicationResponse> getById(String applicationId) {
        return Optional.ofNullable(applicationStore.get(applicationId)).map(this::toResponse);
    }

    @Override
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
                app.getDecisionSnapshot(),
                app.getCreatedAt(),
                app.getUpdatedAt());
    }


    
}
