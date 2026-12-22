package com.autolos.application.listener;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationDecisionService;
import com.autolos.application.service.ApplicationFraudService;
import com.autolos.application.service.ApplicationSubmissionService;
import com.autolos.application.service.FraudReviewClient;
import com.autolos.contracts.dto.FraudAssessmentResponse;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.contracts.events.FraudCaseResolvedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FraudEventListenerTest {
    private final ApplicationFraudService fraud = mock(ApplicationFraudService.class);
    private final ApplicationSubmissionService submission = mock(ApplicationSubmissionService.class);
    private final ApplicationDecisionService decision = mock(ApplicationDecisionService.class);
    private final ApplicationContractService contract = mock(ApplicationContractService.class);
    private final ApplicationRepository repository = mock(ApplicationRepository.class);
    private final FraudReviewClient client = mock(FraudReviewClient.class);
    private final ObjectMapper objectMapper = mock(ObjectMapper.class);
    private final FraudEventListener listener = new FraudEventListener(
        fraud, submission, decision, contract, repository, client, objectMapper);

    @Test
    void clearingReviewResumesDeferredWork() {
        var app = new ApplicationDocument("app", "key");
        app.setFraudStatus("INVESTIGATING");
        var deferred = mock(DecisionRenderedPayload.class);
        app.setPendingFraudDecision(deferred);
        app.setPendingFraudContractId("contract");
        app.setPendingFraudContractDocumentId("document");
        var resolution = resolution();
        var assessment = mock(FraudAssessmentResponse.class);
        when(assessment.caseId()).thenReturn("case");
        when(assessment.disposition()).thenReturn(FraudDisposition.FALSE_POSITIVE);
        when(client.getAssessment("app")).thenReturn(assessment);
        when(objectMapper.convertValue(any(), eq(FraudCaseResolvedEvent.class))).thenReturn(resolution);
        when(repository.findById("app")).thenReturn(Optional.of(app));

        listener.onResolution(DomainEvent.of("FRAUD_HOLD_CLEARED", "app", null, resolution));

        verify(fraud).clearFraudHold("app", "case");
        verify(submission).resumeSubmission("app");
        verify(decision).updateDecision("app", deferred);
        verify(contract).recordContractGenerated("app", "contract", "document");
    }

    @Test
    void oldResolutionCannotClearAnAssessmentBeingCreated() {
        var app = new ApplicationDocument("app", "key");
        app.setFraudStatus("PENDING_MANUAL");
        var resolution = resolution();
        var assessment = mock(FraudAssessmentResponse.class);
        when(assessment.caseId()).thenReturn("case");
        when(assessment.disposition()).thenReturn(FraudDisposition.FALSE_POSITIVE);
        when(client.getAssessment("app")).thenReturn(assessment);
        when(objectMapper.convertValue(any(), eq(FraudCaseResolvedEvent.class))).thenReturn(resolution);
        when(repository.findById("app")).thenReturn(Optional.of(app));

        assertThrows(IllegalStateException.class,
            () -> listener.onResolution(DomainEvent.of("FRAUD_HOLD_CLEARED", "app", null, resolution)));
        verifyNoInteractions(fraud, submission, decision, contract);
    }

    private FraudCaseResolvedEvent resolution() {
        return new FraudCaseResolvedEvent("app", "case", FraudDisposition.FALSE_POSITIVE,
            false, false, "analyst", Instant.now());
    }
}
