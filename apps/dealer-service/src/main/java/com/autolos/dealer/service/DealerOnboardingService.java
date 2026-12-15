package com.autolos.dealer.service;

import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.models.OnboardDealerRequest;

public interface DealerOnboardingService {
    DealerDocument onboard(OnboardDealerRequest request);
}
