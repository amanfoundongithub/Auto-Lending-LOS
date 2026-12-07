package com.autolos.contracts.dto;

import com.autolos.contracts.enums.PayFrequency;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaystubVerificationRequest(
        String applicantType,
        String employerName,
        @NotNull PayFrequency payFrequency,
        @NotNull LocalDate periodStartDate,
        @NotNull LocalDate periodEndDate,
        @NotNull BigDecimal periodGrossAmount,
        @NotNull BigDecimal ytdGrossAmount,
        String documentId
) {}