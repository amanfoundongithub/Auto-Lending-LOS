package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;

public interface ApplicationSubmissionService {
    ApplicationResponse createDraft(CreateApplicationRequest request);
    ApplicationResponse submit(String applicationId);
}
