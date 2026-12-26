package com.autolos.dealer.service.impl;

import com.autolos.contracts.dto.DealerOriginationProfileDto;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.contracts.enums.DealerStatus;
import com.autolos.dealer.domain.RooftopBranch;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.mapper.DealerOriginationProfileMapper;
import com.autolos.dealer.service.DealerProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class DealerProfileServiceImpl implements DealerProfileService {

    private final DealerRepository dealerRepository;
    private final DealerOriginationProfileMapper mapper;

    @Override
    public DealerOriginationProfileDto getOriginationProfile(String dealerId, String rooftopId) {

        DealerDocument dealer = dealerRepository.findById(dealerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No dealer found with given Id"));

        if(dealer.getStatus() != DealerStatus.ACTIVE && dealer.getStatus() != DealerStatus.PROBATION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dealer status is " + dealer.getStatus());
        }

        if(dealer.getLicenseExpiryDate() != null && !dealer.getLicenseExpiryDate().isAfter(LocalDate.now())){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dealer license expired on " + dealer.getLicenseExpiryDate());
        }

        RooftopBranch rooftop = dealer.getRooftopBranch(rooftopId);
        if(rooftop == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rooftop id not found");
        }

        if(!rooftop.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rooftop is not active.");
        }

        if (dealer.getProgramTerms() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Dealer program terms are not configured");
        }
        return mapper.toDto(dealer, rooftop);
    }
}
