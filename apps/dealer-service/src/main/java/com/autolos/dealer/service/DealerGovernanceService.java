package com.autolos.dealer.service;

import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.models.UpdateGovernanceRequest;

public interface DealerGovernanceService {
    DealerDocument updateGovernance(String dealerId, UpdateGovernanceRequest request);
}
