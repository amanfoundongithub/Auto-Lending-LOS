package com.autolos.decision.compliance.handlers;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.decision.compliance.ComplianceContext;
import com.autolos.decision.compliance.ComplianceHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class SSNIssuanceHandler implements ComplianceHandler {

    private static final LocalDate SSN_SYSTEM_LAUNCH = LocalDate.of(1936, 1, 1);

    @Override
    public void handle(ComplianceContext context) {
        ApplicantDto primary = context.getPrimary();
        if (primary != null && primary.dateOfBirth() != null && primary.dateOfBirth().isBefore(SSN_SYSTEM_LAUNCH)) {
            context.setSsnIssuedPriorToDob(true);
            context.addDisqualification(
                "RED_FLAG_SSN_CHRONOLOGY: Primary DOB predates national social security system"
            );
            log.warn("SSN chronology red flag detected for primary applicant: {}", context.getPrimaryFullName());
        }
    }
}
