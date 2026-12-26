package com.autolos.dealer.models;

import com.autolos.contracts.enums.DealerTier;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerProgramTerms;
import com.autolos.contracts.enums.DealerStatus;
import java.time.Instant;

public record DealerResponse(
        String dealerId,
        String legalBusinessName,
        DealerStatus status,
        DealerTier tier,
        DealerProgramTerms programTerms,
        Instant updatedAt
) {
    public static DealerResponse from(DealerDocument dealer) {
        return new DealerResponse(dealer.getId(), dealer.getLegalBusinessName(), dealer.getStatus(),
            dealer.getDealerTier(), dealer.getProgramTerms(), dealer.getUpdatedAt());
    }
}
