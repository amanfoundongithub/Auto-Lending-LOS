package com.autolos.decision.underwriting.handlers;

import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.decision.compliance.ComplianceScreeningService;
import com.autolos.decision.underwriting.UnderwritingContext;
import com.autolos.decision.underwriting.UnderwritingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class ComplianceScreeningHandler implements UnderwritingHandler {

    private final ComplianceScreeningService complianceScreeningService;

    @Override
    public void handle(UnderwritingContext context) {
        log.info("[COMPLIANCE SCREENING HANDLER] Starting compliance screening stage...");
        ComplianceCheckResult complianceCheckResult = complianceScreeningService.screen(
            context.getApp().primaryApplicant(), context.getCoApplicants(),
            context.getApp().primaryApplicantDetails(), context.getApp().coApplicantDetails()
        );
        if(hasSanctionsFlag(context.getCustomerExposure())) {
            complianceCheckResult = includeHouseholdSanctions(complianceCheckResult, context.getCustomerExposure());
        }
        context.setCompliance(complianceCheckResult);
        if (!complianceCheckResult.passed()) {
            context.getAdverseReasons().addAll(complianceCheckResult.complianceDisqualifications());
            context.setTerminalDecision(
                context.toComplianceDecline(complianceCheckResult, complianceCheckResult.complianceDisqualifications())
            );
            return;
        }
        if (complianceCheckResult.requiredMitigatingStipulations() != null) {
            context.getStips().addAll(complianceCheckResult.requiredMitigatingStipulations());
        }
    }

    private boolean hasSanctionsFlag(CustomerExposureResponse exposure) {
        return exposure != null && ("FLAGGED_SANCTIONS".equalsIgnoreCase(exposure.customerStatus())
            || "CONFIRMED_HIT".equalsIgnoreCase(exposure.ofacSanctionsStatus())
            || exposure.anyLinkedMemberSanctioned());
    }

    private ComplianceCheckResult includeHouseholdSanctions(
        ComplianceCheckResult compliance,
        CustomerExposureResponse exposure) {
        List<String> disqualifications = new ArrayList<>(compliance.complianceDisqualifications());
        String detail;
        if (exposure.anyLinkedMemberSanctioned()) {
            detail = "A linked household member is flagged for sanctions";
            disqualifications.add("OFAC_SANCTION_VIOLATION: A linked household member is flagged for sanctions");
        } else {
            detail = "The customer profile is flagged for sanctions";
            disqualifications.add("OFAC_SANCTION_VIOLATION: The customer profile is flagged for sanctions");
        }
        return new ComplianceCheckResult(
            false,
            true,
            compliance.ofacHitDetails() == null ? detail : compliance.ofacHitDetails() + "; " + detail,
            compliance.ssnDeceasedRecord(),
            compliance.ssnIssuedPriorToDob(),
            compliance.addressMismatch(),
            compliance.highRiskAddress(),
            compliance.requiredMitigatingStipulations(),
            disqualifications,
            compliance.screenedAt());
    }

}
