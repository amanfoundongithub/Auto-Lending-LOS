package com.autolos.application.service;

import com.autolos.application.models.ApplicationResponse;

public interface ApplicationStipService {
    ApplicationResponse verifyStipulation(String applicationId, String stipCode, String underwriterId, String underwriterNotes);
    ApplicationResponse waiveStipulation(String applicationId, String stipCode, String underwriterId, String underwriterNotes);
}
