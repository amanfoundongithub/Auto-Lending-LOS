package com.autolos.application.mapper;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.ApplicantDetails;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.domain.UnderwritingSnapshot;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.events.DecisionRenderedPayload;

public interface ApplicationMapper {
    ApplicationResponse     toResponse(ApplicationDocument document);
    ApplicantDto toApplicantDto(ApplicantDetails applicant);
    ApplicationSubmittedPayload toSubmittedPayload(ApplicationDocument document, DealerOptionDetails selectedOption);
    DecisionRenderedPayload toDecisionRenderedPayload(String applicationId, UnderwritingSnapshot s);
}
