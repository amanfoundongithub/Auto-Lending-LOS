package com.autolos.dealer.controller;

import com.autolos.contracts.dto.DealerProfileDto;
import com.autolos.dealer.service.DealerProgramRegistry;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dealers")
public class DealerController {
    private final DealerProgramRegistry registry;

    public DealerController(DealerProgramRegistry registry) {
        this.registry = registry;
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
