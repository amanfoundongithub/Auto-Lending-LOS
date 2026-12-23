package com.autolos.decision.compliance.handlers;

import com.autolos.contracts.dto.ComplianceCheckResult;
import com.autolos.decision.compliance.ComplianceContext;
import com.autolos.decision.compliance.ComplianceHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@Order(6)
@RequiredArgsConstructor
@Slf4j
public class ComplianceDecisionHandler implements ComplianceHandler {

    @Override
    public void handle(ComplianceContext context) {
        boolean passed = context.getDisqualifications().isEmpty();

        if (!passed) {
            log.error(
                "[COMPLIANCE SCREENING FAILED] Primary='{}', Disqualifications={}",
                context.getPrimaryFullName(),
                context.getDisqualifications()
            );
        } else {
            log.info(
                "[COMPLIANCE SCREENING PASSED] Primary='{}', MitigatingStips={}",
                context.getPrimaryFullName(),
                context.getMitigatingStips()
            );
        }

        ComplianceCheckResult result = new ComplianceCheckResult(
            passed,
            context.isOfacHit(),
            context.getOfacDetails(),
            context.isDeceasedHit(),
            context.isSsnIssuedPriorToDob(),
            context.isAddressMismatch(),
            context.isHighRiskAddress(),
            List.copyOf(context.getMitigatingStips()),
            List.copyOf(context.getDisqualifications()),
            Instant.now()
        );

        context.setResult(result);
    }
}
