package com.autolos.application.validator;

import com.autolos.application.domain.ApplicationDocument;

import java.util.List;

public interface SubmissionReadinessValidator {
    List<String> validate(ApplicationDocument applicationDocument);
}
