package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.NewApplicationRequest;
import com.autolos.application.models.UpdateApplicationRequest;

public interface ApplicationDraftService {

    // Creates a new application based on provided record
    ApplicationResponse init(NewApplicationRequest request, String idempotencyKey);

    // Update an existing application
    ApplicationResponse patch(UpdateApplicationRequest request, String applicationId);


}
