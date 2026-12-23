package com.autolos.decision.compliance.handlers;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.decision.compliance.ComplianceContext;
import com.autolos.decision.compliance.ComplianceHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class DeceasedSSNHandler implements ComplianceHandler {

    private static final Set<String> DECEASED_TAX_IDS = Set.of(
        "666-00-1111",
        "999-99-9999"
    );

    @Override
    public void handle(ComplianceContext context) {
        boolean deceasedHit = context.getHouseholdApplicants().stream()
            .map(ApplicantDto::taxId)
            .filter(taxId -> taxId != null && !taxId.isBlank())
            .anyMatch(DECEASED_TAX_IDS::contains);

        if (deceasedHit) {
            context.setDeceasedHit(true);
            context.addDisqualification(
                "RED_FLAG_DECEASED_SSN: Tax ID recorded in Social Security Administration Death Records"
            );
            log.warn("Deceased SSN hit detected for primary applicant: {}", context.getPrimaryFullName());
        }
    }
}
