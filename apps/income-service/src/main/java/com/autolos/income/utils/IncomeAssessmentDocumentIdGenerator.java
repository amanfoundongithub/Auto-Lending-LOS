package com.autolos.income.utils;

import java.util.UUID;

public final class IncomeAssessmentDocumentIdGenerator {

    private IncomeAssessmentDocumentIdGenerator() {
        throw new UnsupportedOperationException("This method is not supported!");
    }

    public static String generateUniqueId() {
        return "INC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

}
