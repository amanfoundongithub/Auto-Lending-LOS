package com.autolos.dealer.domain;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SettlementBankAccount {
    private String beneficiaryLegalName;       // Must match DealerDocument.legalBusinessName
    private String bankName;                   // e.g., "ICICI Bank" or "JPMorgan Chase"
    private String accountType;                // COMMERCIAL_CHECKING, CURRENT_ACCOUNT
    private String accountNumberMasked;        // e.g., "XXXXXX4829" (safe for UI display)
    private String accountVaultToken;          // Token resolved by funding-service payment gateway
    private String routingOrIfscCode;          // IFSC (India) or ABA Routing Number (US)
    private BigDecimal holdbackReservePercent; // e.g., 2.00% held in dealer reserve escrow
    private boolean pennyDropVerified;         // Confirms micro-deposit / penny-drop verification passed
    private Instant verifiedAt;
}
