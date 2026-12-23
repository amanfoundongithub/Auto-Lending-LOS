package com.autolos.decision.compliance.handlers;

import com.autolos.contracts.dto.ApplicantDto;
import com.autolos.contracts.events.SubmissionApplicantDetails;
import com.autolos.decision.compliance.ComplianceContext;
import com.autolos.decision.compliance.ComplianceHandler;
import com.autolos.decision.utils.StringUtility;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
@Order(4)
@RequiredArgsConstructor
@Slf4j
public class HighRiskAddressHandler implements ComplianceHandler {

    private static final List<String> HIGH_RISK_ADDRESS_INDICATORS = List.of(
        "PO BOX",
        "P.O. BOX",
        "MAIL DROP",
        "UPS STORE",
        "FREIGHT FORWARDING",
        "SUITE PMB"
    );

    @Override
    public void handle(ComplianceContext context) {
        boolean emailFlagged = context.getHouseholdApplicants().stream()
            .map(ApplicantDto::email)
            .filter(Objects::nonNull)
            .anyMatch(email -> email.toLowerCase().contains("pobox"));

        boolean addressFlagged = context.getDetailedApplicants().stream()
            .map(SubmissionApplicantDetails::address)
            .filter(Objects::nonNull)
            .map(address -> String.join(" ",
                StringUtility.nullToEmpty(address.addressLine1()),
                StringUtility.nullToEmpty(address.addressLine2()),
                StringUtility.nullToEmpty(address.city()),
                StringUtility.nullToEmpty(address.state())))
            .map(String::toUpperCase)
            .anyMatch(address -> HIGH_RISK_ADDRESS_INDICATORS.stream().anyMatch(address::contains));

        if (emailFlagged || addressFlagged) {
            context.setHighRiskAddress(true);
            log.warn("High-risk address indicator detected for primary applicant: {}", context.getPrimaryFullName());
        }
    }

}
