package com.autolos.decision.compliance.handlers;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.decision.compliance.ComplianceContext;
import com.autolos.decision.compliance.ComplianceHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
@RequiredArgsConstructor
@Slf4j
public class AddressMismatchHandler implements ComplianceHandler {

    @Override
    public void handle(ComplianceContext context) {
        boolean addressMismatch = context.getHouseholdApplicants().stream()
            .map(ApplicantDto::employmentDurationMonths)
            .anyMatch(months -> months != null && months < 6);

        if (addressMismatch) {
            context.setAddressMismatch(true);
            context.addMitigatingStip("MANDATORY_RESIDENCE_PROOF_UTILITY_BILL");
            log.info("Address mismatch detected for primary applicant: {}", context.getPrimaryFullName());
        }

        if (context.isHighRiskAddress()) {
            context.addMitigatingStip("MANDATORY_PHYSICAL_ADDRESS_AFFIDAVIT");
            context.addMitigatingStip("MANDATORY_GOVERNMENT_ID_VERIFICATION");
            log.info("High-risk address mitigations added for primary applicant: {}", context.getPrimaryFullName());
        }
    }
}
