package com.autolos.application.scheduler;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.repository.ApplicationRepository;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.ApplicationExpiredPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.EventPublisher;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ApplicationExpirationSweeper {

    private static final Logger log = LoggerFactory.getLogger(ApplicationExpirationSweeper.class);

    private final ApplicationRepository repository;
    private final EventPublisher eventPublisher;

    private static final Set<ApplicationStatus> RATE_LOCK_ELIGIBLE_STATUSES = Set.of(
            ApplicationStatus.DECIDED_APPROVED,
            ApplicationStatus.DECIDED_CONDITIONALLY_APPROVED,
            ApplicationStatus.STIPULATIONS_PENDING,
            ApplicationStatus.STIPULATIONS_CLEARED
    );

    private static final Set<ApplicationStatus> NON_TERMINAL_STATUSES = Set.of(
            ApplicationStatus.DRAFT,
            ApplicationStatus.SUBMITTED,
            ApplicationStatus.IN_REVIEW,
            ApplicationStatus.DECIDED_APPROVED,
            ApplicationStatus.DECIDED_CONDITIONALLY_APPROVED,
            ApplicationStatus.DECIDED_COUNTER_OFFER,
            ApplicationStatus.STIPULATIONS_PENDING,
            ApplicationStatus.STIPULATIONS_CLEARED,
            ApplicationStatus.RATE_EXPIRED
    );

    public ApplicationExpirationSweeper(ApplicationRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Runs every 60 seconds to sweep expired rate locks and stale applications.
     */
    @Scheduled(fixedDelay = 60000)
    public void sweepExpiredRecords() {
        Instant now = Instant.now();
        sweepRateLocks(now);
        sweepTotalExpirations(now);
    }

    private void sweepRateLocks(Instant now) {
        List<ApplicationDocument> apps = repository.findAll();
        for (ApplicationDocument doc : apps) {
            if (!doc.isFraudHoldActive() && RATE_LOCK_ELIGIBLE_STATUSES.contains(doc.getStatus())
                    && doc.getRateLockExpiresAt() != null
                    && doc.getRateLockExpiresAt().isBefore(now)) {

                doc.setStatus(ApplicationStatus.RATE_EXPIRED);
                doc.setUpdatedAt(now);
                repository.save(doc);

                log.warn("[RATE LOCK EXPIRED] AppId='{}', ExpiredAt='{}' -> Transited to RATE_EXPIRED",
                        doc.getId(), doc.getRateLockExpiresAt());
            }
        }
    }

    private void sweepTotalExpirations(Instant now) {
        List<ApplicationDocument> apps = repository.findAll();
        for (ApplicationDocument doc : apps) {
            if (!doc.isFraudHoldActive() && NON_TERMINAL_STATUSES.contains(doc.getStatus())
                    && doc.getApplicationExpiresAt() != null
                    && doc.getApplicationExpiresAt().isBefore(now)) {

                doc.setStatus(ApplicationStatus.EXPIRED);
                doc.setUpdatedAt(now);
                repository.save(doc);

                log.warn("[APPLICATION EXPIRED] AppId='{}', TTL ExpiredAt='{}' -> Transited to EXPIRED",
                        doc.getId(), doc.getApplicationExpiresAt());

                ApplicationExpiredPayload payload = new ApplicationExpiredPayload(
                        doc.getId(),
                        doc.getDealerId(),
                        "APPLICATION_TTL_EXCEEDED_30_DAYS",
                        now
                );

                DomainEvent<ApplicationExpiredPayload> event = DomainEvent.of(
                        "APPLICATION_EXPIRED",
                        doc.getId(),
                        "system-ttl-sweeper",
                        payload
                );
                eventPublisher.publish(event);
            }
        }
    }
}
