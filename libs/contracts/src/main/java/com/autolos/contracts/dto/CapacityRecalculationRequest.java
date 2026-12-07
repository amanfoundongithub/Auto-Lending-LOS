package com.autolos.contracts.dto;

import java.math.BigDecimal;

public record CapacityRecalculationRequest(
        BigDecimal revisedGrossHouseholdIncome,
        BigDecimal householdHousingExpense,
        BigDecimal primaryBureauDebt,
        BigDecimal coBureauDebt,
        BigDecimal contractMonthlyPayment
) {}