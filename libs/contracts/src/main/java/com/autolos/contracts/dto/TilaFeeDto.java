package com.autolos.contracts.dto;

import java.math.BigDecimal;

/** A deal fee and whether it is included in the amount financed. */
public record TilaFeeDto(
        String description,
        BigDecimal amount,
        String paidTo,
        boolean includedInAmountFinanced) {}
