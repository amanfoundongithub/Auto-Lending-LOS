package com.autolos.credit.controller;

import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.credit.service.BureauSimulatorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/credit")
public class CreditController {

    private final BureauSimulatorService bureauSimulatorService;

    public CreditController(BureauSimulatorService bureauSimulatorService) {
        this.bureauSimulatorService = bureauSimulatorService;
    }

    @PostMapping("/bureau-pull")
    public ResponseEntity<CreditBureauReportResponse> pullReport(@RequestBody CreditBureauPullRequest request) {
        return ResponseEntity.ok(bureauSimulatorService.pullReport(request));
    }
}