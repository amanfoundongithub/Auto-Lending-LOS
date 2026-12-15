package com.autolos.dealer.domain;

import com.autolos.contracts.enums.DealerTier;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DealerProgramTerms {

    public static final int DEFAULT_EPO_CLAWBACK_WINDOW_DAYS = 180;
    public static final int DEFAULT_TITLE_PERFECTION_SLA_DAYS = 45;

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

    /**
     * Seeds default commercial terms from the assigned DealerTier starting today.
     */
    public static DealerProgramTerms fromTierDefaults(DealerTier tier) {
        return fromTierDefaults(tier, LocalDate.now());
    }

    /**
     * Seeds default commercial terms from the assigned DealerTier with an explicit effective date.
     */
    public static DealerProgramTerms fromTierDefaults(DealerTier tier, LocalDate effectiveFrom) {
        DealerTier resolvedTier = tier != null ? tier : DealerTier.STANDARD;
        LocalDate startDate = effectiveFrom != null ? effectiveFrom : LocalDate.now();

        return DealerProgramTerms.builder()
            .maxMarkupBpsStandard(resolvedTier.getMaxMarkupBpsStandard())
            .maxMarkupBpsExtendedTerm(resolvedTier.getMaxMarkupBpsExtendedTerm())
            .reserveSplitPercent(resolvedTier.getReserveSplitPercent())
            .maxAdvanceLtvPercentNew(resolvedTier.getMaxLtvNewPercent())
            .maxAdvanceLtvPercentUsed(resolvedTier.getMaxLtvUsedPercent())
            .maxBackEndAncillaryPercent(resolvedTier.getMaxBackEndPercent())
            .flatOriginationFee(resolvedTier.getFlatOriginationFee())
            .epoClawbackWindowDays(DEFAULT_EPO_CLAWBACK_WINDOW_DAYS)
            .titlePerfectionSlaDays(DEFAULT_TITLE_PERFECTION_SLA_DAYS)
            .effectiveFrom(startDate)
            .effectiveUntil(null)
            .build();
    }

    /**
     * Fills in any unset/null fields on a custom negotiated terms object using the given DealerTier defaults.
     */
    public DealerProgramTerms withDefaultsFrom(DealerTier tier) {
        DealerProgramTerms defaults = fromTierDefaults(tier, this.effectiveFrom);

        return DealerProgramTerms.builder()
            .maxMarkupBpsStandard(this.maxMarkupBpsStandard > 0 ? this.maxMarkupBpsStandard : defaults.getMaxMarkupBpsStandard())
            .maxMarkupBpsExtendedTerm(this.maxMarkupBpsExtendedTerm > 0 ? this.maxMarkupBpsExtendedTerm : defaults.getMaxMarkupBpsExtendedTerm())
            .reserveSplitPercent(this.reserveSplitPercent != null ? this.reserveSplitPercent : defaults.getReserveSplitPercent())
            .maxAdvanceLtvPercentNew(this.maxAdvanceLtvPercentNew != null ? this.maxAdvanceLtvPercentNew : defaults.getMaxAdvanceLtvPercentNew())
            .maxAdvanceLtvPercentUsed(this.maxAdvanceLtvPercentUsed != null ? this.maxAdvanceLtvPercentUsed : defaults.getMaxAdvanceLtvPercentUsed())
            .maxBackEndAncillaryPercent(this.maxBackEndAncillaryPercent != null ? this.maxBackEndAncillaryPercent : defaults.getMaxBackEndAncillaryPercent())
            .flatOriginationFee(this.flatOriginationFee != null ? this.flatOriginationFee : defaults.getFlatOriginationFee())
            .epoClawbackWindowDays(this.epoClawbackWindowDays > 0 ? this.epoClawbackWindowDays : defaults.getEpoClawbackWindowDays())
            .titlePerfectionSlaDays(this.titlePerfectionSlaDays > 0 ? this.titlePerfectionSlaDays : defaults.getTitlePerfectionSlaDays())
            .effectiveFrom(this.effectiveFrom != null ? this.effectiveFrom : defaults.getEffectiveFrom())
            .effectiveUntil(this.effectiveUntil)
            .build();
    }

    /**
     * Convenience helper for term-aware markup validation (<= 72 months vs 75-84 months).
     */
    public int getEffectiveMaxMarkupBps(int termMonths) {
        return termMonths > 72 ? maxMarkupBpsExtendedTerm : maxMarkupBpsStandard;
    }
}
