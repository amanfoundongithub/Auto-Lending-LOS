package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;

import java.util.Optional;

public interface ApplicationLifecycleService {
    Optional<ApplicationResponse> getById(String applicationId);
    ApplicationResponse reRateApplication(String applicationId);
}
