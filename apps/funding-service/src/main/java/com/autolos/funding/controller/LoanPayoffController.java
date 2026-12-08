package com.autolos.funding.controller;

import com.autolos.contracts.dto.EarlyPayoffRequest;
import com.autolos.contracts.dto.EarlyPayoffResult;
import com.autolos.funding.domain.FundedLoanDocument;
import com.autolos.funding.service.RecourseClawbackService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/funding/loans")
public class LoanPayoffController {

    private final RecourseClawbackService clawbackService;

    public LoanPayoffController(RecourseClawbackService clawbackService) {
        this.clawbackService = clawbackService;
    }

    @PostMapping("/seed")
    public ResponseEntity<FundedLoanDocument> seedLoan(@RequestBody FundedLoanDocument loan) {
        return ResponseEntity.ok(clawbackService.registerFundedLoan(loan));
    }

    @PostMapping("/{loanId}/payoff")
    public ResponseEntity<EarlyPayoffResult> payoffLoan(
            @PathVariable String loanId,
            @RequestBody EarlyPayoffRequest request) {
        return ResponseEntity.ok(clawbackService.processEarlyPayoff(loanId, request));
    }
}