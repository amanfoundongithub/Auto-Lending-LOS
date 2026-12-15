package com.autolos.dealer.service;

import com.autolos.dealer.domain.DealerDocument;

public interface DealerProfileService {
    DealerDocument getOriginationProfile(String dealerId, String rooftopId);
}
