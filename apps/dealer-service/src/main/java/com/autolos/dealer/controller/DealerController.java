package com.autolos.dealer.controller;

import com.autolos.contracts.dto.DealerOriginationProfileDto;
import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.dto.DealerSettlementInstructionsDto;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.models.AddRooftopRequest;
import com.autolos.dealer.models.DealerResponse;
import com.autolos.dealer.models.OnboardDealerRequest;
import com.autolos.dealer.models.UpdateGovernanceRequest;
import com.autolos.dealer.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dealers")
public class DealerController {

    private final DealerOnboardingService dealerOnboardingService;
    private final DealerRooftopService    dealerRooftopService;
    private final DealerProfileService    dealerProfileService;
    private final DealerReserveService    dealerReserveService;
    private final DealerSettlementService dealerSettlementService;
    private final DealerGovernanceService dealerGovernanceService;
    private final DealerSearchService     dealerSearchService;

    @GetMapping
    public ResponseEntity<List<DealerDocument>> search(
        @RequestParam("q") String query
    ) {
        return ResponseEntity.status(HttpStatus.OK)
            .body(
                dealerSearchService.search(query)
            );
    }

    @PostMapping
    public ResponseEntity<DealerDocument> onboard(
        @Valid @RequestBody OnboardDealerRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(dealerOnboardingService.onboard(request));
    }

    @PostMapping("/rooftop")
    public ResponseEntity<DealerDocument> newRooftop(
        @RequestParam("dealerId") String dealerId,
        @Valid @RequestBody AddRooftopRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(dealerRooftopService.addRooftop(dealerId, request));
    }

    @GetMapping("/profile")
    public ResponseEntity<DealerOriginationProfileDto> getOriginationProfile(
        @RequestParam(name = "dealerId", required = true) String dealerId,
        @RequestParam(name = "rooftopId", required = true) String rooftopId
    ) {
        return ResponseEntity.status(HttpStatus.OK)
            .body(dealerProfileService.getOriginationProfile(dealerId, rooftopId));
    }

    @PostMapping("/{dealerId}/reserve")
    public ResponseEntity<DealerReserveDetails> calculateReserve(
        @PathVariable String dealerId,
        @Valid @RequestBody DealerReserveCalculationRequest request
    ) {
        return ResponseEntity.ok(dealerReserveService.calculateReserve(dealerId, request));
    }

    @GetMapping("/{dealerId}/settlement-instructions")
    public ResponseEntity<DealerSettlementInstructionsDto> getSettlementInstructions(
        @PathVariable String dealerId
    ) {
        return ResponseEntity.ok(dealerSettlementService.getSettlementInstructions(dealerId));
    }

    @PatchMapping("/{dealerId}/governance")
    public ResponseEntity<DealerResponse> updateGovernance(
        @PathVariable String dealerId,
        @Valid @RequestBody UpdateGovernanceRequest request
    ) {
        return ResponseEntity.ok(DealerResponse.from(dealerGovernanceService.updateGovernance(dealerId, request)));
    }

}
