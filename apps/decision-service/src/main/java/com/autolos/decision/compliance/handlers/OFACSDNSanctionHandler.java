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
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class OFACSDNSanctionHandler implements ComplianceHandler {

    private static final Set<String> SANCTIONED_ENTITIES = Set.of(
        "VIKTOR BOUT",
        "JOAQUIN GUZMAN",
        "DMITRY SHAMILOV",
        "REZA ZARRAB"
    );

    @Override
    public void handle(ComplianceContext context) {
        String primaryFullName = context.getPrimaryFullName();
        if (SANCTIONED_ENTITIES.contains(primaryFullName)) {
            context.markOfacHit("PRIMARY_APPLICANT_MATCH: " + primaryFullName + " flagged on OFAC SDN Sanctions List");
            context.addDisqualification("OFAC_SANCTION_VIOLATION: Applicant identified on active federal sanctions registry");
            log.warn("OFAC SDN hit for primary applicant: {}", primaryFullName);
        }

        for (ApplicantDto coApplicant : context.getCoApplicants()) {
            if (coApplicant == null) {
                continue;
            }
            String coFullName = (nullToEmpty(coApplicant.firstName()) + " " + nullToEmpty(coApplicant.lastName()))
                .trim()
                .toUpperCase();
            if (SANCTIONED_ENTITIES.contains(coFullName)) {
                context.markOfacHit("CO_APPLICANT_MATCH: " + coFullName + " flagged on OFAC SDN Sanctions List");
                context.addDisqualification(
                    "OFAC_SANCTION_VIOLATION: Co-applicant " + coFullName + " identified on active federal sanctions registry"
                );
                log.warn("OFAC SDN hit for co-applicant: {}", coFullName);
            }
        }
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
