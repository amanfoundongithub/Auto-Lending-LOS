package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;

public interface ApplicationCounterOfferService {
    ApplicationResponse acceptCounterOffer(String applicationId, String acceptedBy);
    ApplicationResponse rejectCounterOffer(String applicationId, String reason);
}
