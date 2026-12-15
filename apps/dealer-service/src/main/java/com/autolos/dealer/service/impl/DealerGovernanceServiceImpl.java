package com.autolos.dealer.service.impl;

import com.autolos.contracts.events.DealerGovernanceUpdatedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerProgramTerms;
import com.autolos.dealer.models.UpdateGovernanceRequest;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerGovernanceService;
import com.autolos.messaging.EventPublisher;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DealerGovernanceServiceImpl implements DealerGovernanceService {

    private final DealerRepository dealerRepository;
    private final EventPublisher eventPublisher;

    @Override
    public DealerDocument updateGovernance(String dealerId, UpdateGovernanceRequest request) {
        DealerDocument dealer = dealerRepository.findById(dealerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dealer not found"));

        if (request.newStatus() != null) {
            dealer.setStatus(request.newStatus());
        }

        if (request.newTier() != null && request.newTier() != dealer.getDealerTier()) {
            dealer.setDealerTier(request.newTier());
            if (request.resetTermsToTierDefaults()) {
                dealer.setProgramTerms(DealerProgramTerms.fromTierDefaults(request.newTier(), LocalDate.now()));
            }
        }

        DealerDocument saved = dealerRepository.save(dealer);
        eventPublisher.publish(DomainEvent.of(
            "dealer.governance.updated",
            dealerId,
            null,
            new DealerGovernanceUpdatedPayload(
                dealerId,
                saved.getStatus() == null ? null : saved.getStatus().name(),
                saved.getDealerTier(),
                request.auditReason(),
                Instant.now())
        ));
        return saved;
    }
}
