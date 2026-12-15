package com.autolos.dealer.service;

import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.models.AddRooftopRequest;

public interface DealerRooftopService {
    DealerDocument addRooftop(String dealerId, AddRooftopRequest request);
}
