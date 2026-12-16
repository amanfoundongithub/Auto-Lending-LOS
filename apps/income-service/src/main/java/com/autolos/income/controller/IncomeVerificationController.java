package com.autolos.income.controller;

import com.autolos.contracts.dto.QualifyingIncomeSummary;
import com.autolos.income.models.AnalyzeBankCashflowRequest;
import com.autolos.income.models.IncomeAssessmentResponse;
import com.autolos.income.models.VerifyPaystubRequest;
import com.autolos.income.models.VerifyTaxReturnRequest;
import com.autolos.income.service.IncomeVerificationService;
import com.autolos.security.UserContextHolder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/income/applications/{applicationId}")
@RequiredArgsConstructor
public class IncomeVerificationController {

    private final IncomeVerificationService incomeService;

    @GetMapping("/summary")
    public ResponseEntity<QualifyingIncomeSummary> getQualifyingSummary(@PathVariable String applicationId) {
        return ResponseEntity.ok(incomeService.getQualifyingSummary(applicationId));
    }

    @GetMapping
    public ResponseEntity<IncomeAssessmentResponse> getDetailedAssessment(@PathVariable String applicationId) {
        return ResponseEntity.ok(incomeService.getDetailedAssessment(applicationId));
    }

    @PostMapping("/paystub")
    public ResponseEntity<IncomeAssessmentResponse> verifyPaystub(
        @PathVariable String applicationId,
        @Valid @RequestBody VerifyPaystubRequest request) {
        return ResponseEntity.ok(incomeService.verifyPaystub(applicationId, request, currentActor()));
    }

    @PostMapping("/tax-return")
    public ResponseEntity<IncomeAssessmentResponse> verifyTaxReturn(
        @PathVariable String applicationId,
        @Valid @RequestBody VerifyTaxReturnRequest request) {
        return ResponseEntity.ok(incomeService.verifyTaxReturn(applicationId, request, currentActor()));
    }

    @PostMapping("/cashflow")
    public ResponseEntity<IncomeAssessmentResponse> analyzeBankCashflow(
        @PathVariable String applicationId,
        @Valid @RequestBody AnalyzeBankCashflowRequest request) {
        return ResponseEntity.ok(incomeService.analyzeBankCashflow(applicationId, request, currentActor()));
    }

    private String currentActor() {
        var ctx = UserContextHolder.get();
        return ctx != null && ctx.userId() != null ? ctx.userId() : "SYSTEM_UW";
    }
}
