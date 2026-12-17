package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;

public interface ApplicationSubmissionService {
    ApplicationResponse submit(String applicationId, String idempotencyKey);
    void resumeSubmission(String applicationId);
}
