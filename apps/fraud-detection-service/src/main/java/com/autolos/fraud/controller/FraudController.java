package com.autolos.fraud.controller;

import com.autolos.contracts.dto.FraudAssessmentResponse;
import com.autolos.contracts.dto.FraudEvaluateRequest;
import com.autolos.contracts.dto.ResolveFraudCaseRequest;
import com.autolos.contracts.enums.FraudDisposition;
import com.autolos.fraud.domain.FraudCaseDocument;
import com.autolos.fraud.service.FraudRuleEngineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fraud")
@RequiredArgsConstructor
public class FraudController {

    private final FraudRuleEngineService fraudRuleEngineService;

    @PostMapping("/evaluate")
    public ResponseEntity<FraudAssessmentResponse> evaluate(@Valid @RequestBody FraudEvaluateRequest request) {
        return ResponseEntity.ok(fraudRuleEngineService.evaluate(request));
    }

    @PostMapping("/review")
    public ResponseEntity<FraudAssessmentResponse> requestReview(@Valid @RequestBody FraudEvaluateRequest request) {
        return ResponseEntity.ok(fraudRuleEngineService.requestReview(request));
    }

    @GetMapping("/applications/{applicationId}")
    public ResponseEntity<FraudAssessmentResponse> getByApplicationId(@PathVariable String applicationId) {
        return ResponseEntity.ok(fraudRuleEngineService.getByApplicationId(applicationId));
    }

    @GetMapping("/cases")
    public ResponseEntity<List<FraudCaseDocument>> listCases(
        @RequestParam(required = false) FraudDisposition status) {
        return ResponseEntity.ok(fraudRuleEngineService.listCases(status));
    }

    @PostMapping("/cases/{caseId}/resolve")
    public ResponseEntity<FraudAssessmentResponse> resolveCase(
        @PathVariable String caseId,
        @Valid @RequestBody ResolveFraudCaseRequest request,
        @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String analystUserId) {
        return ResponseEntity.ok(fraudRuleEngineService.resolveCase(caseId, request, analystUserId));
    }
}
