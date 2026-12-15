package com.autolos.dealer.controller;

import com.autolos.contracts.dto.DealerProfileDto;
import com.autolos.contracts.dto.DealerOriginationProfileDto;
import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.models.AddRooftopRequest;
import com.autolos.dealer.models.OnboardDealerRequest;
import com.autolos.dealer.service.DealerOnboardingService;
import com.autolos.dealer.service.DealerProfileService;
import com.autolos.dealer.service.DealerProgramRegistry;
import java.util.List;

import com.autolos.dealer.service.DealerRooftopService;
import com.autolos.dealer.service.DealerReserveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dealers")
public class DealerController {

    private final DealerProgramRegistry registry;
    private final DealerOnboardingService dealerOnboardingService;
    private final DealerRooftopService    dealerRooftopService;
    private final DealerProfileService    dealerProfileService;
    private final DealerReserveService    dealerReserveService;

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

    @GetMapping("/{dealerId}")
    public DealerProfileDto getDealer(@PathVariable String dealerId) {
        return registry.getProfile(dealerId);
    }

    @GetMapping
    public List<DealerProfileDto> getDealers() {
        return registry.getProfiles();
    }

    @PutMapping("/{dealerId}")
    public DealerProfileDto registerDealer(@PathVariable String dealerId, @RequestBody DealerProfileDto profile) {
        if (!dealerId.equals(profile.dealerId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Path dealerId must match profile dealerId");
        }
        registry.register(profile);
        return profile;
    }
}
