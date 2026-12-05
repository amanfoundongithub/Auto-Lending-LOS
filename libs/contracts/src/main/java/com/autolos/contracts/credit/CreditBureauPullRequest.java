package com.autolos.contracts.credit;

public record CreditBureauPullRequest(
        String applicantTaxId,
        String firstName,
        String lastName,
        String dateOfBirth) {}