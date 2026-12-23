package com.autolos.decision.underwriting;

import com.autolos.contracts.dto.CustomerExposureResponse;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.SubmissionDealScenario;
import com.autolos.decision.client.CustomerServiceClient;
import com.autolos.decision.decisionService.DecisionRenderedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class UnderwritingService {

    private final List<UnderwritingHandler> handlers;
    private final CustomerServiceClient customerServiceClient;
    private final DecisionRenderedService decisionRenderedService;

    public DecisionRenderedPayload evaluate(ApplicationSubmittedPayload app) {
        log.info("[UNDERWRITING SERVICE] Starting evaluation pipeline for appId={}", app.applicationId());

        UnderwritingContext context = UnderwritingContext.initialize(
            app,
            selectedDealStructure(app),
            getCustomerExposure(app)
        );

        for (UnderwritingHandler handler : handlers) {
            handler.handle(context);
            if (context.getTerminalDecision() != null) {
                log.info("[UNDERWRITING SERVICE] Pipeline terminated at {} with status={}",
                    handler.getClass().getSimpleName(),
                    context.getTerminalDecision().decisionStatus());
                DecisionRenderedPayload payload =  context.getTerminalDecision();
                decisionRenderedService.dispatchDecision(payload);
                return payload;
            }
        }

        throw new IllegalStateException(
            "Underwriting pipeline completed without rendering a decision for application " + app.applicationId()
        );
    }

    private DealStructureDto selectedDealStructure(ApplicationSubmittedPayload application) {
        List<SubmissionDealScenario> scenarios = application.dealScenarios();
        if (scenarios != null && !scenarios.isEmpty()) {
            SubmissionDealScenario selected = scenarios.stream()
                .filter(scenario -> application.selectedDealScenarioId() != null
                    ? application.selectedDealScenarioId().equals(scenario.scenarioId())
                    : scenario.selected())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                    "No selected deal scenario in submission " + application.applicationId()));
            if (selected.underwritingInputs() == null) {
                throw new IllegalArgumentException(
                    "Selected deal scenario has no underwriting inputs: " + selected.scenarioId());
            }
            return selected.underwritingInputs();
        }
        if (application.dealStructure() == null) {
            throw new IllegalArgumentException(
                "Submission has no deal structure: " + application.applicationId());
        }
        return application.dealStructure();
    }

    private CustomerExposureResponse getCustomerExposure(ApplicationSubmittedPayload app) {
        String customerId = app.customerId();
        if (customerId == null || customerId.isBlank()) {
            customerId = app.primaryApplicant() == null ? null : app.primaryApplicant().customerId();
        }
        if (customerId == null || customerId.isBlank()) {
            return null;
        }
        return customerServiceClient.getExposure(customerId).orElse(null);
    }
}
