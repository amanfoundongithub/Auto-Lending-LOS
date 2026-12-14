package com.autolos.contracts.events;

import java.math.BigDecimal;

public record CoApplicantCreditScore(
    String customerId,
    String firstName,
    String lastName,
    Integer creditScore,
    BigDecimal monthlyDebtObligations,
    boolean hasBankruptcy
) {}
