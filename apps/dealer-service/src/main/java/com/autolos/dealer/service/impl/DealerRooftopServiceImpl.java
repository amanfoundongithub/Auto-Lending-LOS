package com.autolos.dealer.service.impl;

import com.autolos.dealer.domain.DealerDocument;
import com.autolos.contracts.enums.DealerStatus;
import com.autolos.dealer.domain.RooftopBranch;
import com.autolos.dealer.models.AddRooftopRequest;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerRooftopService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class DealerRooftopServiceImpl implements DealerRooftopService {

    private final DealerRepository dealerRepository;

    @Override
    public DealerDocument addRooftop(String dealerId, AddRooftopRequest request) {
        DealerDocument dealer = dealerRepository.findById(dealerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No dealer found for the given Id"));

        if(dealer.getStatus() == DealerStatus.TERMINATED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot add rooftop request to a terminated dealer");
        }

        // TODO: Check if branch is there or not.

        RooftopBranch newBranch = RooftopBranch.builder()
            .rooftopId(request.rooftopId())
            .name(request.name())
            .streetAddress(request.streetAddress())
            .city(request.city())
            .state(request.state())
            .postalCode(request.postalCode())
            .phone(request.phone())
            .generalManagerName(request.generalManagerName())
            .active(true)
            .onboardedAt(Instant.now())
            .build();
        dealer.addRooftopBranch(newBranch);

        return dealerRepository.save(dealer);
    }

}
