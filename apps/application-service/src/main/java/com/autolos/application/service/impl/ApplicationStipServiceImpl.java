package com.autolos.application.service.impl;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.application.service.ApplicationContractService;
import com.autolos.application.service.ApplicationStipService;
import com.autolos.application.service.FraudHoldGuard;
import com.autolos.contracts.enums.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ApplicationStipServiceImpl implements ApplicationStipService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationStipServiceImpl.class);

    private final ApplicationRepository  repository;
    private final ApplicationMapper          mapper;
    private final ApplicationContractService contractService;

    @Override
    public ApplicationResponse verifyStipulation(String applicationId, String stipCode, String underwriterId, String underwriterNotes) {
        return processStipsReview(
            applicationId,
            stipCode,
            underwriterId,
            underwriterNotes,
            true
        );
    }

    @Override
    public ApplicationResponse waiveStipulation(String applicationId, String stipCode, String underwriterId, String underwriterNotes) {
        return processStipsReview(
            applicationId,
            stipCode,
            underwriterId,
            underwriterNotes,
            false
        );
    }

    private ApplicationResponse processStipsReview(
        String applicationId,
        String stipCode,
        String underwriterId,
        String underwriterNotes,
        boolean isVerify
    ) {
        ApplicationDocument doc = repository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        FraudHoldGuard.requireNoHold(doc);
        if (doc.getStipulations() != null) {
            doc.getStipulations().stream()
                .filter(s -> s.getStipulationCode().equalsIgnoreCase(stipCode))
                .findFirst()
                .ifPresent(s -> {
                    if (isVerify) {
                        s.verify(underwriterId, underwriterNotes);
                        log.info("[STIP VERIFIED] AppId='{}', Stip='{}', By='{}'", applicationId, stipCode,
                            underwriterId);
                    } else {
                        s.waive(underwriterId, underwriterNotes);
                        log.info("[STIP WAIVED] AppId='{}', Stip='{}', By='{}'", applicationId, stipCode,
                            underwriterId);
                    }
                });
        }

        if (doc.areAllStipulationsCleared() && doc.getStatus() == ApplicationStatus.STIPULATIONS_PENDING) {
            doc.setStatus(ApplicationStatus.STIPULATIONS_CLEARED);
            log.info("[ALL STIPS CLEARED] Transitioning AppId='{}' to STIPULATIONS_CLEARED", applicationId);
            contractService.publishReadyForContract(doc);
        }

        doc.setUpdatedAt(Instant.now());
        return mapper.toResponse(repository.save(doc));
    }

}
