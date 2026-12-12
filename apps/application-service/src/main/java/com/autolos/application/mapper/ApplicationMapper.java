package com.autolos.application.mapper;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;

public interface ApplicationMapper {
    LoanApplicationDocument toDocument(CreateApplicationRequest request, String appId, String custId);
    ApplicationResponse     toResponse(LoanApplicationDocument document);
}
