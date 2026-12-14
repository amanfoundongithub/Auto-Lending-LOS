package com.autolos.application.controller;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.application.models.NewApplicationRequest;
import com.autolos.application.models.UpdateApplicationRequest;
import com.autolos.application.models.SignContractRequest;
import com.autolos.application.service.*;
import com.autolos.contracts.dto.ManualUnderwritingDecisionRequest;
import com.autolos.contracts.dto.PaystubVerificationRequest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/applications")
public class LoanApplicationController {

    private final ApplicationIncomeVerificationService incomeVerificationService;
    private final ApplicationSubmissionService   submissionService;
    private final ApplicationLifecycleService    lifecycleService;
    private final ApplicationStipService         stipService;
    private final ApplicationContractService     contractService;
    private final ApplicationFundingService      fundingService;
    private final ApplicationDecisionService     decisionService;
    private final ApplicationCounterOfferService counterOfferService;
    private final ApplicationDraftService        draftService;

    @PostMapping
    public ResponseEntity<ApplicationResponse> createDraft(
        @RequestHeader("Idempotency-Key") String idempotencyKey,
        @Valid @RequestBody NewApplicationRequest request
    ) {
        ApplicationResponse created = draftService.init(request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApplicationResponse> patchDraft(
        @PathVariable String id,
        @Valid @RequestBody UpdateApplicationRequest request
    ) {
        return ResponseEntity.ok(draftService.patch(request, id));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ApplicationResponse> submit(
        @PathVariable String id,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        return ResponseEntity.ok(submissionService.submit(id, idempotencyKey));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponse> getById(
        @PathVariable String id
    ) {
        return lifecycleService.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/stipulations/{stipCode}/verify")
    public ResponseEntity<ApplicationResponse> verifyStipulation(
            @PathVariable String id,
            @PathVariable String stipCode,
            @RequestParam(defaultValue = "UW-ADMIN") String underwriterId,
            @RequestParam(defaultValue = "Verified") String notes
    ) {
        return ResponseEntity.ok(stipService.verifyStipulation(id, stipCode, underwriterId, notes));
    }

    @PostMapping("/{id}/stipulations/{stipCode}/waive")
    public ResponseEntity<ApplicationResponse> waiveStipulation(
        @PathVariable String id,
        @PathVariable String stipCode,
        @RequestParam(defaultValue = "UW-ADMIN") String underwriterId,
        @RequestParam(defaultValue = "Verified") String notes
    ) {
        return ResponseEntity.ok(stipService.waiveStipulation(id, stipCode, underwriterId, notes));
    }

    @PostMapping("/{id}/sign")
    public ResponseEntity<ApplicationResponse> signContract(
            @PathVariable String id,
            @RequestBody(required = false) SignContractRequest request,
            HttpServletRequest httpRequest
    ) {
        String role = (request != null && request.signerRole() != null) ? request.signerRole() : "PRIMARY";
        String signer = (request != null && request.signerName() != null) ? request.signerName() : "Aman Raj";
        String forwardedFor = httpRequest.getHeader("X-Forwarded-For");
        String ip = forwardedFor != null && !forwardedFor.isBlank()
                ? forwardedFor.split(",")[0].trim()
                : (request != null && request.ipAddress() != null) ? request.ipAddress() : httpRequest.getRemoteAddr();
        return ResponseEntity.ok(contractService.signContract(id, role, signer, ip));
    }

    @PostMapping("/{id}/request-funding")
    public ResponseEntity<ApplicationResponse> requestFunding(
        @PathVariable String id
    ) {
        return ResponseEntity.ok(fundingService.requestFunding(id));
    }

    @PostMapping("/{id}/workbench/decide")
    public ResponseEntity<ApplicationResponse> decideManualReview(
        @PathVariable String id,
        @Valid @RequestBody ManualUnderwritingDecisionRequest request
    ) {
        return ResponseEntity.ok(decisionService.applyUnderwriterDecision(id, request));
    }

    @PostMapping("/{id}/counter-offer/accept")
    public ResponseEntity<ApplicationResponse> acceptCounterOffer(
        @PathVariable String id,
        @RequestBody(required = false) AcceptCounterRequest request
    ) {
        String acceptedBy = (request != null && request.acceptedBy() != null) ? request.acceptedBy() : "DEALER-USER";
        return ResponseEntity.ok(counterOfferService.acceptCounterOffer(id, acceptedBy));
    }

    @PostMapping("/{id}/counter-offer/reject")
    public ResponseEntity<ApplicationResponse> rejectCounterOffer(
        @PathVariable String id,
        @RequestBody(required = false) RejectCounterRequest request
    ) {
        String reason = (request != null && request.reason() != null) ? request.reason()
                : "Customer declined additional down payment";
        return ResponseEntity.ok(counterOfferService.rejectCounterOffer(id, reason));
    }

    @PostMapping("/{id}/re-rate")
    public ResponseEntity<ApplicationResponse> reRateApplication(
        @PathVariable String id
    ) {
        return ResponseEntity.ok(lifecycleService.reRateApplication(id));
    }

    @GetMapping("/workbench/manual-queue")
    public ResponseEntity<List<ApplicationResponse>> getManualReviewQueue() {
        return ResponseEntity.ok(decisionService.getManualReviewQueue());
    }

    @PostMapping("/{id}/stipulations/income-verification")
    public ResponseEntity<ApplicationResponse> verifyIncomePaystub(
            @PathVariable String id,
            @Valid @RequestBody PaystubVerificationRequest request) {
        return ResponseEntity.ok(incomeVerificationService.verifyPaystubIncome(id, request));
    }

    public record AcceptCounterRequest(
        String acceptedBy
    ) {}

    public record RejectCounterRequest(
        String reason
    ) {}

}
