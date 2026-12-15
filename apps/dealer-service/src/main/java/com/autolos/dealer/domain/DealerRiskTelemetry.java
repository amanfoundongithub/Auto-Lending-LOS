package com.autolos.dealer.domain;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Builder
public class DealerRiskTelemetry {
    private int activeFundedLoansCount;
    private BigDecimal totalActiveFundedVolume;
    private int openTitleDefectCount;          // Incremented by TitleSlaWatchdog when title > 45 days overdue
    private int firstPaymentDefaultCount;      // Loans defaulting within first 90 days
    private BigDecimal epoClawbackBalance;     // Owed reserve clawbacks deducted from future disbursements
    private Instant lastTitleBreachAt;
    private Instant lastRiskReviewAt;
    private Set<String> processedTitleSlaEventIds;
    private Set<String> processedClawbackEventIds;

    public boolean recordTitleSlaBreach(String eventId, Instant breachedAt) {
        if (eventId != null) {
            if (processedTitleSlaEventIds == null) processedTitleSlaEventIds = new HashSet<>();
            if (!processedTitleSlaEventIds.add(eventId)) return false;
        }
        openTitleDefectCount++;
        lastTitleBreachAt = breachedAt != null ? breachedAt : Instant.now();
        return true;
    }

    public boolean recordClawback(String eventId, BigDecimal amount) {
        if (eventId != null) {
            if (processedClawbackEventIds == null) processedClawbackEventIds = new HashSet<>();
            if (!processedClawbackEventIds.add(eventId)) return false;
        }
        epoClawbackBalance = (epoClawbackBalance == null ? BigDecimal.ZERO : epoClawbackBalance)
            .add(amount == null ? BigDecimal.ZERO : amount.max(BigDecimal.ZERO));
        return true;
    }

    public static DealerRiskTelemetry init() {
        return new DealerRiskTelemetry(
            0,
            BigDecimal.ZERO,
            0,
            0,
            BigDecimal.ZERO,
            null,
            Instant.now(),
            new HashSet<>(),
            new HashSet<>()
        );
    }
}
