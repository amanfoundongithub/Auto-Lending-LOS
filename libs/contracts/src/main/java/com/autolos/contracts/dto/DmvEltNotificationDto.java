package com.autolos.contracts.dto;

import com.autolos.contracts.enums.TitleDefectType;
import java.time.LocalDate;

public record DmvEltNotificationDto(
        String loanId,
        String vin,
        String stateCode,                     // e.g. "TX", "CA", "FL"
        String eltLienholderCode,             // Expected lender code (e.g., "TX-AUTOLOS-01")
        String stateTitleNumber,              // Blank if rejected
        Integer lienSequenceNumber,           // Must be 1 for first-lien perfection
        boolean approved,
        TitleDefectType defectType,
        String defectNotes,
        LocalDate transactionDate
) {}