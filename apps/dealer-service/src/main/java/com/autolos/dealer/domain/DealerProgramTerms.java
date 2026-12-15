package com.autolos.dealer.domain;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DealerProgramTerms {
    private int maxMarkupBpsStandard;              // e.g., 200 bps (2.00%) for terms <= 72 months
    private int maxMarkupBpsExtendedTerm;          // e.g., 150 bps (1.50%) for 75-84 month loans
    private BigDecimal reserveSplitPercent;        // e.g., 75.00% dealer share of rate markup finance charge
    private BigDecimal maxAdvanceLtvPercentNew;    // e.g., 125.00% max LTV on new cars
    private BigDecimal maxAdvanceLtvPercentUsed;   // e.g., 115.00% max LTV on used cars
    private BigDecimal maxBackEndAncillaryPercent; // e.g., 15.00% cap on GAP/VSC relative to vehicle value
    private BigDecimal flatOriginationFee;         // Optional flat bonus per funded contract
    private int epoClawbackWindowDays;             // e.g., 90 or 180 days (Early Payoff recourse window)
    private int titlePerfectionSlaDays;            // e.g., 45 days to deliver perfected lien title
    private LocalDate effectiveFrom;
    private LocalDate effectiveUntil;
}
