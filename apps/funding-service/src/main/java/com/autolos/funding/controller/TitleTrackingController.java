package com.autolos.funding.controller;

import com.autolos.contracts.dto.DmvEltNotificationDto;
import com.autolos.contracts.dto.TitleDefectCureRequest;
import com.autolos.contracts.dto.TitleSlaSweepReport;
import com.autolos.funding.domain.VehicleTitleRecord;
import com.autolos.funding.service.TitlePerfectionService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/funding/titles")
public class TitleTrackingController {

    private final TitlePerfectionService perfectionService;

    public TitleTrackingController(TitlePerfectionService perfectionService) {
        this.perfectionService = perfectionService;
    }

    public record SeedTitleRequest(
            String loanId,
            String dealerId,
            String vin,
            String stateCode,
            LocalDate fundedDate,
            BigDecimal loanAmount
    ) {}

    @PostMapping("/seed")
    public ResponseEntity<VehicleTitleRecord> seedTitleRecord(@RequestBody SeedTitleRequest req) {
        return ResponseEntity.ok(perfectionService.registerFundedLoanTitle(
                req.loanId(),
                req.dealerId(),
                req.vin(),
                req.stateCode(),
                req.fundedDate(),
                req.loanAmount()
        ));
    }

    @PostMapping("/inbound-elt")
    public ResponseEntity<VehicleTitleRecord> handleInboundElt(@RequestBody DmvEltNotificationDto notification) {
        return ResponseEntity.ok(perfectionService.processInboundElt(notification));
    }

    @PostMapping("/cure")
    public ResponseEntity<VehicleTitleRecord> cureDefect(@RequestBody TitleDefectCureRequest req) {
        return ResponseEntity.ok(perfectionService.cureDefect(req));
    }

    @PostMapping("/run-sla-sweep")
    public ResponseEntity<TitleSlaSweepReport> runSlaSweep() {
        return ResponseEntity.ok(perfectionService.runSlaEvaluationSweep());
    }

    @GetMapping("/{loanId}")
    public ResponseEntity<VehicleTitleRecord> getTitleRecord(@PathVariable String loanId) {
        return ResponseEntity.ok(perfectionService.getTitleStatus(loanId));
    }
}