package com.autolos.dealer.domain;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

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

    public static DealerRiskTelemetry init() {
        return new DealerRiskTelemetry(
            0,
            BigDecimal.ZERO,
            0,
            0,
            BigDecimal.ZERO,
            null,
            Instant.now()
        );
    }
}
