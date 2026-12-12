package com.autolos.application.mapper.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.contracts.enums.ApplicationStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ApplicationMapperImpl implements ApplicationMapper {

    @Override
    public LoanApplicationDocument toDocument(CreateApplicationRequest request, String applicationId, String customerId) {
        return new LoanApplicationDocument(
            applicationId,
            request.dealerId(),
            customerId,
            ApplicationStatus.DRAFT,
            request.primaryApplicant(),
            request.coApplicant(),
            request.vehicle(),
            request.dealStructure(),
            null,
            Instant.now(),
            Instant.now());
    }

    @Override
    public ApplicationResponse toResponse(LoanApplicationDocument doc) {
        return new ApplicationResponse(
            doc.getId(),
            doc.getDealerId(),
            doc.getCustomerId(),
            doc.getStatus(),
            doc.getPrimaryApplicant(),
            doc.getCoApplicant(),
            doc.getVehicle(),
            doc.getDealStructure(),
            doc.getSnapshot(),
            doc.getStipulations(),
            doc.getActiveCounterOffer(),
            doc.getAdverseActionNoticeId(),
            doc.getAdverseActionGeneratedAt(),
            doc.getContractId(),
            doc.getContractDocumentId(),
            doc.getPrimarySignatureRecord(),
            doc.getCoApplicantSignatureRecord(),
            doc.getRateLockExpiresAt(),
            doc.getApplicationExpiresAt(),
            doc.getUnderwriterOverrides(),
            doc.getIncomeVerificationResult(),
            doc.getLoanId(),
            doc.getFundedAt(),
            doc.getCreatedAt(),
            doc.getUpdatedAt());
    }

}
