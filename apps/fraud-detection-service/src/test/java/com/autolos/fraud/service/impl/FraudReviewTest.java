package com.autolos.fraud.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.autolos.contracts.dto.FraudEvaluateRequest;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.fraud.domain.FraudAssessmentDocument;
import com.autolos.fraud.domain.FraudCaseDocument;
import com.autolos.fraud.repository.FraudAssessmentRepository;
import com.autolos.fraud.repository.FraudCaseRepository;
import com.autolos.fraud.repository.VelocityFingerprintRepository;
import com.autolos.messaging.EventPublisher;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FraudReviewTest {
    @Test
    void manualReviewCreatesCaseEvenWhenScoreIsBelowThreshold() {
        var assessments = mock(FraudAssessmentRepository.class);
        var cases = mock(FraudCaseRepository.class);
        var fingerprints = mock(VelocityFingerprintRepository.class);
        var publisher = mock(EventPublisher.class);
        when(assessments.save(any(FraudAssessmentDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cases.save(any(FraudCaseDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        var service = new FraudRuleEngineServiceImpl(assessments, fingerprints, cases, publisher);
        ReflectionTestUtils.setField(service, "holdScoreThreshold", 45);
        ReflectionTestUtils.setField(service, "autoDeclineScoreThreshold", 80);
        var request = new FraudEvaluateRequest("app", "dealer", null, "customer", "tax",
            null, null, null, List.of(), "vin", null, null, null, null, null, null);

        var result = service.requestReview(request);

        assertEquals(0, result.fraudScore());
        assertTrue(result.fundingBlocked());
        assertEquals(FraudDisposition.INVESTIGATING, result.disposition());
        assertNotNull(result.caseId());
        verify(publisher).publish(any());
    }
}
