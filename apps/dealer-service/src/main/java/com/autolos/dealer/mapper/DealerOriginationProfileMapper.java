package com.autolos.dealer.mapper;

import com.autolos.contracts.dto.DealerOriginationProfileDto;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerProgramTerms;
import com.autolos.dealer.domain.RooftopBranch;
import org.springframework.stereotype.Component;

@Component
public class DealerOriginationProfileMapper {

    public DealerOriginationProfileDto toDto(DealerDocument dealer, RooftopBranch rooftop) {
        DealerProgramTerms terms = dealer.getProgramTerms().withDefaultsFrom(dealer.getDealerTier());
        return new DealerOriginationProfileDto(
                dealer.getId(),
                rooftop.getRooftopId(),
                dealer.getLegalBusinessName(),
                dealer.getDealerTier(),
                terms.getMaxMarkupBpsStandard(),
                terms.getMaxMarkupBpsExtendedTerm(),
                terms.getReserveSplitPercent(),
                terms.getMaxAdvanceLtvPercentNew(),
                terms.getMaxAdvanceLtvPercentUsed(),
                terms.getMaxBackEndAncillaryPercent(),
                terms.getFlatOriginationFee(),
                terms.getEpoClawbackWindowDays(),
                terms.getTitlePerfectionSlaDays(),
                dealer.getLicenseExpiryDate());
    }
}
