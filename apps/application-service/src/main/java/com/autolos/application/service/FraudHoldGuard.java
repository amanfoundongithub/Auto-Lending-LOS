package com.autolos.application.service;

import com.autolos.application.domain.ApplicationDocument;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class FraudHoldGuard {
    private FraudHoldGuard() {}

    public static void requireNoHold(ApplicationDocument app) {
        if (app.isFraudHoldActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Cannot proceed while fraud hold is active (case: " + app.getFraudCaseId() + ")");
        }
    }
}
