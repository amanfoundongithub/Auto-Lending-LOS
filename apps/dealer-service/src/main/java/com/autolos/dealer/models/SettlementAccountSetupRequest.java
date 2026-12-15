package com.autolos.dealer.models;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SettlementAccountSetupRequest(
    @NotBlank @Size(max = 150)
    String beneficiaryLegalName,

    @NotBlank @Size(max = 100)
    String bankName,

    @NotBlank
    @Pattern(regexp = "^(COMMERCIAL_CHECKING|CURRENT_ACCOUNT)$", message = "Invalid account type")
    String accountType,

    @NotBlank
    @Pattern(regexp = "^[0-9]{8,20}$", message = "Account number must be 8 to 20 digits")
    String rawAccountNumber,

    @NotBlank
    @Pattern(regexp = "^([A-Z]{4}0[A-Z0-9]{6}|[0-9]{9})$", message = "Must be a valid 11-char IFSC or 9-digit ABA routing number")
    String routingOrIfscCode
) {}
