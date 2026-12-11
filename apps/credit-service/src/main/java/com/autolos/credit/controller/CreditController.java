package com.autolos.credit.controller;

import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.credit.service.CreditIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/credit")
public class CreditController {

    private final CreditIntegrationService creditIntegrationService;

    @PostMapping("/bureau-pull")
    public ResponseEntity<CreditBureauReportResponse> pullReport(@RequestBody CreditBureauPullRequest request) {
        return ResponseEntity.ok(creditIntegrationService.pullReport(request));
    }

}
