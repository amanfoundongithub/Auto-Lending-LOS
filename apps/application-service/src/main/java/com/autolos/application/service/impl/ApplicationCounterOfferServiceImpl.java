package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.domain.StipulationItem;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationCounterOfferService;
import com.autolos.contracts.dto.CounterOfferDetails;
import com.autolos.contracts.dto.DealStructureDto;
import com.autolos.contracts.enums.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ApplicationCounterOfferServiceImpl implements ApplicationCounterOfferService {

    private final LoanApplicationRepository  repository;
    private final ApplicationContractService contractService;
    private final ApplicationMapper          mapper;

    @Override
    public ApplicationResponse acceptCounterOffer(String applicationId, String acceptedBy) {
        LoanApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.DECIDED_COUNTER_OFFER) {
            throw new IllegalStateException(
                "Only DECIDED_COUNTER_OFFER applications can be accepted. Current: " + doc.getStatus());
        }

        CounterOfferDetails counter = doc.getActiveCounterOffer();
        if (counter == null) {
            throw new IllegalStateException("No active counter offer found for application: " + applicationId);
        }

        DealStructureDto original = doc.getDealStructure();
        DealStructureDto restructured = new DealStructureDto(
            counter.counterLoanAmount(),
            counter.requiredTotalDownPayment(),
            original.tradeInAllowance(),
            original.tradeInPayoff(),
            counter.proposedTenorMonths() != null ? counter.proposedTenorMonths() : original.tenorMonths(),
            original.gapInsuranceAmount(),
            original.warrantyAmount(),
            original.dealerMarkupRate());

        doc.setDealStructure(restructured);

        List<StipulationItem> stips = doc.getStipulations() != null ? new ArrayList<>(doc.getStipulations())
            : new ArrayList<>();
        if (doc.getSnapshot() != null && doc.getSnapshot().requiredStipulations() != null) {
            for (String code : doc.getSnapshot().requiredStipulations()) {
                boolean exists = stips.stream().anyMatch(s -> s.getStipulationCode().equalsIgnoreCase(code));
                if (!exists) {
                    stips.add(new StipulationItem(code));
                }
            }
        }
        doc.setStipulations(stips);

        if (doc.areAllStipulationsCleared()) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            contractService.publishReadyForContract(doc);
        } else {
            doc.setStatus(ApplicationStatus.STIPULATIONS_PENDING);
        }

        doc.setUpdatedAt(Instant.now());
        log.info(
            "[COUNTER OFFER ACCEPTED] AppId='{}' by '{}', Deal restructured to LoanAmount='${}', DownPayment='${}'",
            applicationId, acceptedBy, restructured.requestedLoanAmount(), restructured.downPayment());

        return mapper.toResponse(repository.save(doc));
    }

    @Override
    public ApplicationResponse rejectCounterOffer(String applicationId, String reason) {
        LoanApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        if (doc.getStatus() != ApplicationStatus.DECIDED_COUNTER_OFFER) {
            throw new IllegalStateException(
                "Only DECIDED_COUNTER_OFFER applications can be rejected. Current: " + doc.getStatus());
        }

        doc.setStatus(ApplicationStatus.DECIDED_DECLINED);
        doc.setUpdatedAt(Instant.now());
        log.info("[COUNTER OFFER REJECTED] AppId='{}', Reason='{}' -> Transited to DECIDED_DECLINED", applicationId,
            reason);

        return mapper.toResponse(repository.save(doc));
    }

}
