package com.autolos.application.service.impl;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.LoanApplicationService;
import com.autolos.messaging.EventPublisher;

@Service 
public class LoanApplicationServiceImpl implements LoanApplicationService {

    private final EventPublisher eventPublisher;
    private final LoanApplicationRepository repository;

    public LoanApplicationServiceImpl(EventPublisher eventPublisher, LoanApplicationRepository repository) {
        this.eventPublisher = eventPublisher;
        this.repository = repository;
    }

    @Override 
    public ApplicationResponse createDraft(CreateApplicationRequest request) {

        String appId = "APP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String customerId = request.primaryApplicant().customerId() != null
                ? request.primaryApplicant().customerId()
                : "CUST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        LoanApplicationDocument doc = new LoanApplicationDocument(
                appId,
                request.dealerId(),
                customerId,
                ApplicationStatus.DRAFT,
                request.primaryApplicant(),
                request.coApplicant(),
                request.vehicle(),
                request.dealStructure(),
                null,
                Instant.now(),
                Instant.now()
        );

        LoanApplicationDocument saved = repository.save(doc);
        return toResponse(saved);
    }

    @Override 
    public ApplicationResponse submit(String applicationId) {

        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));
        if (doc.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT applications can be submitted. Current: " + doc.getStatus());
        }

        doc.setStatus(ApplicationStatus.SUBMITTED);
        doc.setUpdatedAt(Instant.now());
        LoanApplicationDocument saved = repository.save(doc);

        ApplicationSubmittedPayload payload = new ApplicationSubmittedPayload(
                saved.getId(),
                saved.getDealerId(),
                saved.getCustomerId(),
                saved.getPrimaryApplicant(),
                saved.getCoApplicant(),
                saved.getVehicle(),
                saved.getDealStructure()
        );

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        DomainEvent<ApplicationSubmittedPayload> event = DomainEvent.of(
                "APPLICATION_SUBMITTED",
                saved.getId(),
                correlationId,
                payload
        );

        eventPublisher.publish(event);
        return toResponse(saved);
    }

    @Override
    public Optional<ApplicationResponse> getById(String applicationId) {
        return repository.findById(applicationId).map(this::toResponse);
    }

    @Override
    public void updateDecision(String applicationId, DecisionRenderedPayload payload) {
        LoanApplicationDocument doc = repository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.SUBMITTED) {
            throw new IllegalStateException("Application must be in SUBMITTED state before applying a decision. Current: " + doc.getStatus());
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
                Instant.now()
        );

        doc.setStatus(payload.decisionStatus());
        doc.setSnapshot(snapshot);
        doc.setUpdatedAt(Instant.now());

        repository.save(doc);
    }

    private ApplicationResponse toResponse(LoanApplicationDocument doc) {
        return new ApplicationResponse(
                doc.getId(),
                doc.getDealerId(),
                doc.getCustomerId(),
                doc.getStatus(),
                doc.getVehicle(),
                doc.getDealStructure(),
                doc.getSnapshot(),
                doc.getCreatedAt(),
                doc.getUpdatedAt()
        );
    }
    
}
