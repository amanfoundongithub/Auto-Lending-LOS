package com.autolos.decision.compliance;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ComplianceScreeningService {

    private final List<ComplianceHandler> handlers;

    public ComplianceCheckResult screen(ApplicantDto primary, List<ApplicantDto> coApplicants) {
        return screen(primary, coApplicants, null, List.of());
    }

    public ComplianceCheckResult screen(ApplicantDto primary, ApplicantDto coApplicant) {
        return screen(primary, coApplicant == null ? List.of() : List.of(coApplicant));
    }

    public ComplianceCheckResult screen(
        ApplicantDto primary,
        List<ApplicantDto> coApplicants,
        SubmissionApplicantDetails primaryDetails,
        List<SubmissionApplicantDetails> coApplicantDetails) {

        ComplianceContext context = new ComplianceContext(
            primary,
            coApplicants,
            primaryDetails,
            coApplicantDetails
        );

        for (ComplianceHandler handler : handlers) {
            handler.handle(context);
        }

        return context.getResult();
    }
}
