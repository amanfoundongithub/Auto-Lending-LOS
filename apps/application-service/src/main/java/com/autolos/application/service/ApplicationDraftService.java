package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.NewApplicationRequest;

public interface ApplicationDraftService {

    // Creates a new application based on provided record
    ApplicationResponse init(NewApplicationRequest request, String idempotencyKey);

}
