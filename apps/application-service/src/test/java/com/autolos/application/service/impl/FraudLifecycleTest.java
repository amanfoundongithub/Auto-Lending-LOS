package com.autolos.application.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerDetails;
import com.autolos.application.domain.VehicleDetails;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationFraudService;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.validator.SubmissionReadinessValidator;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.messaging.EventPublisher;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class FraudLifecycleTest {
    @Test
    void heldSubmissionDoesNotPublishUnderwritingEvent() {
        var repo = mock(ApplicationRepository.class);
        var publisher = mock(EventPublisher.class);
        var validator = mock(SubmissionReadinessValidator.class);
        var fraud = mock(ApplicationFraudService.class);
        var mapper = mock(ApplicationMapper.class);
        var app = new ApplicationDocument("app-1", "key");
        app.setPrimaryApplicant(ApplicantDetails.builder().taxIdentifier("tax").build());
        app.setDealerDetails(DealerDetails.builder().dealerId("dealer").build());
        app.setVehicleDetails(VehicleDetails.builder().vin("vin").build());
        when(repo.findById("app-1")).thenReturn(Optional.of(app));
        when(repo.save(any(ApplicationDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(validator.validate(app)).thenReturn(List.of());
        when(fraud.evaluateSubmission(app)).thenReturn(app);

        new ApplicationSubmissionServiceImpl(mapper, repo, publisher, validator, fraud).submit("app-1", "submit-key");

        assertTrue(app.isFraudHoldActive());
        assertEquals(ApplicationStatus.UNDER_FRAUD_REVIEW, app.getStatus());
        assertEquals(ApplicationStatus.SUBMITTED, app.getStatusBeforeFraudHold());
        verifyNoInteractions(publisher);
    }

    @Test
    void fundingIsRejectedBeforeAnySideEffect() {
        var repo = mock(ApplicationRepository.class);
        var publisher = mock(EventPublisher.class);
        var app = new ApplicationDocument("app-1", "key");
        app.setStatus(ApplicationStatus.CONTRACT_SIGNED);
        app.setFraudHoldActive(true);
        app.setFraudCaseId("case-1");
        when(repo.findById("app-1")).thenReturn(Optional.of(app));
        var service = new ApplicationFundingServiceImpl(repo, publisher, mock(ApplicationMapper.class));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.requestFunding("app-1"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("case-1"));
        verify(repo, never()).save(any());
        verifyNoInteractions(publisher);
    }

    @Test
    void decisionArrivingDuringHoldIsDeferred() {
        var repo = mock(ApplicationRepository.class);
        var app = new ApplicationDocument("app-1", "key");
        app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        app.setFraudHoldActive(true);
        var payload = mock(DecisionRenderedPayload.class);
        when(repo.findById("app-1")).thenReturn(Optional.of(app));
        var contract = mock(ApplicationContractService.class);
        var publisher = mock(EventPublisher.class);
        var service = new ApplicationDecisionServiceImpl(repo, contract, publisher, mock(ApplicationMapper.class));

        service.updateDecision("app-1", payload);

        assertSame(payload, app.getPendingFraudDecision());
        assertEquals(ApplicationStatus.UNDER_FRAUD_REVIEW, app.getStatus());
        verify(repo).save(app);
        verifyNoInteractions(contract, publisher);
    }
}
