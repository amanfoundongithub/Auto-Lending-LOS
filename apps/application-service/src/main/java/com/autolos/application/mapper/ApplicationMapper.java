package com.autolos.application.mapper;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerOptionDetails;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.contracts.events.ApplicationSubmittedPayload;

public interface ApplicationMapper {
    ApplicationResponse     toResponse(ApplicationDocument document);
    ApplicationSubmittedPayload toSubmittedPayload(ApplicationDocument document, DealerOptionDetails selectedOption);
}
