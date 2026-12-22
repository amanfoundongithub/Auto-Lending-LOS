package com.autolos.application.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.mapper.impl.ApplicationMapperImpl;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.FraudReviewClient;
import com.autolos.contracts.dto.FraudAssessmentResponse;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.contracts.enums.FraudRecommendedAction;
import com.autolos.contracts.enums.FraudRiskLevel;
import com.autolos.contracts.events.ApplicationDeclinedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.EventPublisher;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

class ApplicationFraudServiceTest {
    private final ApplicationRepository repository = mock(ApplicationRepository.class);
    private final FraudReviewClient client = mock(FraudReviewClient.class);
    private final ApplicationMapper mapper = mock(ApplicationMapper.class);
    private final EventPublisher publisher = mock(EventPublisher.class);
    private final ApplicationFraudServiceImpl service = new ApplicationFraudServiceImpl(repository, client, mapper, publisher);
    private ApplicationDocument app;

    @BeforeEach
    void setUp() {
        app = new ApplicationDocument("app-1", "key");
        app.setStatus(ApplicationStatus.CONTRACT_SIGNED);
        when(repository.findById("app-1")).thenReturn(Optional.of(app));
        when(repository.save(any(ApplicationDocument.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void manualReviewHoldsAndRestoresOriginalStage() {
        when(client.evaluate(app, true)).thenReturn(assessment(true));

        service.requestReview("app-1");

        assertTrue(app.isFraudHoldActive());
        assertEquals(ApplicationStatus.UNDER_FRAUD_REVIEW, app.getStatus());
        assertEquals("case-1", app.getFraudCaseId());
        service.clearFraudHold("app-1", "case-1");
        assertFalse(app.isFraudHoldActive());
        assertEquals(ApplicationStatus.CONTRACT_SIGNED, app.getStatus());
    }

    @Test
    void failedRequestRemainsOnHoldAndCanBeRetried() {
        when(client.evaluate(app, true)).thenThrow(new IllegalStateException("unavailable"))
            .thenReturn(assessment(true));
        assertThrows(IllegalStateException.class, () -> service.requestReview("app-1"));
        assertTrue(app.isFraudHoldActive());
        assertEquals("PENDING_MANUAL", app.getFraudStatus());
        service.requestReview("app-1");
        assertEquals("case-1", app.getFraudCaseId());
        assertEquals(ApplicationStatus.CONTRACT_SIGNED, app.getStatusBeforeFraudHold());
    }

    @Test
    void rejectManualReviewAfterFundingHasStarted() {
        app.setStatus(ApplicationStatus.FUNDING_PENDING);
        assertThrows(ResponseStatusException.class, () -> service.requestReview("app-1"));
        verifyNoInteractions(client);
    }

    @Test
    void mismatchedResolutionDoesNotClearHold() {
        app.setFraudHoldActive(true);
        app.setFraudCaseId("case-1");
        assertThrows(ResponseStatusException.class, () -> service.clearFraudHold("app-1", "case-2"));
        assertTrue(app.isFraudHoldActive());
    }

    @Test
    void clearAutomaticAssessmentRestoresSubmittedStatus() {
        app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        app.setStatusBeforeFraudHold(ApplicationStatus.SUBMITTED);
        app.setFraudHoldActive(true);
        when(client.evaluate(app, false)).thenReturn(new FraudAssessmentResponse(
            "assessment", "app-1", 0, FraudRiskLevel.LOW, FraudRecommendedAction.PROCEED,
            FraudDisposition.CLEAR, false, List.of(), null, null));

        service.evaluateSubmission(app);

        assertFalse(app.isFraudHoldActive());
        assertEquals(ApplicationStatus.SUBMITTED, app.getStatus());
        assertNull(app.getStatusBeforeFraudHold());
    }

    @Test
    void flaggedAutomaticAssessmentKeepsSubmissionOnHold() {
        app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        app.setStatusBeforeFraudHold(ApplicationStatus.SUBMITTED);
        app.setFraudHoldActive(true);
        when(client.evaluate(app, false)).thenReturn(assessment(true));

        service.evaluateSubmission(app);

        assertTrue(app.isFraudHoldActive());
        assertEquals(ApplicationStatus.UNDER_FRAUD_REVIEW, app.getStatus());
        assertEquals("case-1", app.getFraudCaseId());
    }

    @Test
    void confirmedFraudPublishesRetryableDeclineWithAllApplicants() {
        var primary = ApplicantDetails.builder().firstName("Primary").lastName("Borrower").build();
        var co1 = ApplicantDetails.builder().firstName("Co1").lastName("Borrower").build();
        var co2 = ApplicantDetails.builder().firstName("Co2").lastName("Borrower").build();
        var realMapper = new ApplicationMapperImpl();
        when(mapper.toApplicantDto(any())).thenAnswer(inv -> realMapper.toApplicantDto(inv.getArgument(0)));
        app.setPrimaryApplicant(primary);
        app.setCoApplicants(List.of(co1, co2));
        app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        app.setStatusBeforeFraudHold(ApplicationStatus.SUBMITTED);
        app.setFraudCaseId("case-1");

        service.declineForConfirmedFraud("app-1", "case-1");
        service.declineForConfirmedFraud("app-1", "case-1");

        assertEquals(ApplicationStatus.DECIDED_DECLINED, app.getStatus());
        ArgumentCaptor<DomainEvent<ApplicationDeclinedPayload>> events = ArgumentCaptor.captor();
        verify(publisher, times(2)).publish(events.capture());
        var first = events.getAllValues().getFirst();
        assertEquals(first.eventId(), events.getAllValues().getLast().eventId());
        assertEquals("APPLICATION_DECLINED", first.eventType());
        assertEquals("Primary", first.payload().primaryApplicant().firstName());
        assertEquals(2, first.payload().coApplicants().size());
        assertEquals(List.of("Confirmed fraud in the application"), first.payload().adverseReasons());
        assertNull(first.payload().creditBureauName());
    }

    @Test
    void confirmedFraudDoesNotIssueDeclineNoticeForFundedLoan() {
        app.setStatus(ApplicationStatus.FUNDED);
        service.declineForConfirmedFraud("app-1", "case-1");
        assertEquals(ApplicationStatus.FUNDED, app.getStatus());
        verifyNoInteractions(publisher);
    }

    @Test
    void failedDeclinePublishCanBeRetried() {
        var applicant = ApplicantDetails.builder().firstName("Jane").lastName("Doe").build();
        app.setPrimaryApplicant(applicant);
        app.setStatus(ApplicationStatus.UNDER_FRAUD_REVIEW);
        app.setFraudCaseId("case-1");
        when(mapper.toApplicantDto(applicant)).thenReturn(new ApplicationMapperImpl().toApplicantDto(applicant));
        doThrow(new IllegalStateException("broker unavailable")).doNothing().when(publisher).publish(any());

        assertThrows(IllegalStateException.class, () -> service.declineForConfirmedFraud("app-1", "case-1"));
        assertNotNull(app.getFraudDeclinedAt());
        service.declineForConfirmedFraud("app-1", "case-1");

        verify(publisher, times(2)).publish(any());
    }

    private FraudAssessmentResponse assessment(boolean blocked) {
        return new FraudAssessmentResponse("assessment", "app-1", 10, FraudRiskLevel.LOW,
            FraudRecommendedAction.HOLD_FOR_INVESTIGATION, FraudDisposition.INVESTIGATING,
            blocked, List.of(), "case-1", null);
    }
}
