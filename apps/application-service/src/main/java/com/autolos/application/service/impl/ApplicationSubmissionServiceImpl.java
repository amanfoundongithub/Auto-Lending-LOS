package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationSubmissionService;
import com.autolos.contracts.constants.ApplicationEvents;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationSubmissionServiceImpl implements ApplicationSubmissionService {

    private final ApplicationMapper         mapper;
    private final LoanApplicationRepository repository;
    private final EventPublisher            eventPublisher;

    @Override
    public ApplicationResponse createDraft(CreateApplicationRequest request) {

        log.info("[APPLICATION_DRAFT] Received request to create a draft for application for customerId={}",
            request.primaryApplicant().customerId());

        String applicationId = generateUniqueApplicationId();

        log.info("[APPLICATION_DRAFT] Assigned unique applicationId={} for the current draft.",
            applicationId);

        String primaryCustomerId = request.primaryApplicant().customerId();
        if(primaryCustomerId == null || primaryCustomerId.isBlank()) {
            primaryCustomerId = generateUniqueCustomerId();
            log.warn("[APPLICATION_DRAFT] No primary customerId is provided. Attaching random customerId={} for reference. ApplicationId={}",
                primaryCustomerId, applicationId);
            // Later, make an async route of here to customer service OR fetch from there.
        }

        // Construct a draft instance with 30 days TTL
        LoanApplicationDocument draftDocument = mapper.toDocument(request, applicationId, primaryCustomerId);
        draftDocument.setApplicationExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));

        // Save the loan document
        LoanApplicationDocument savedDocument = repository.save(draftDocument);
        log.info("[APPLICATION_DRAFT] Successfully saved draft for MongoId={}", savedDocument.getId());

        return mapper.toResponse(savedDocument);
    }

    @Override
    public ApplicationResponse submit(String applicationId) {

        log.info("[APPLICATION_SUBMIT] Received request to submit applicationId={}", applicationId);
        LoanApplicationDocument document = repository.findById(applicationId)
            .orElseThrow( () -> new IllegalArgumentException("Application not found for Id: " + applicationId));

        if(document.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT loans can be submitted. Current milestone: " + document.getStatus());
        }

        document.setStatus(ApplicationStatus.SUBMITTED);
        document.setUpdatedAt(Instant.now());
        LoanApplicationDocument saved = repository.save(document);

        // Send over RabbitMQ for decisioning by decision-service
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
            ApplicationEvents.APPLICATION_SUBMITTED_EVENT,
            saved.getId(),
            correlationId,
            payload
        );

        eventPublisher.publish(event);
        log.info("[APPLICATION_SUBMIT] Successfully submitted applicationId={}", applicationId);

        return mapper.toResponse(saved);
    }



    private String generateUniqueApplicationId() {
        return "APP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String generateUniqueCustomerId() {
        return "CUST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

}
