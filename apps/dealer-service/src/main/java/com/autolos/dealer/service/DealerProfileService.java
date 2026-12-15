package com.autolos.dealer.service;

import com.autolos.contracts.dto.DealerOriginationProfileDto;

public interface DealerProfileService {
    DealerOriginationProfileDto getOriginationProfile(String dealerId, String rooftopId);
}
