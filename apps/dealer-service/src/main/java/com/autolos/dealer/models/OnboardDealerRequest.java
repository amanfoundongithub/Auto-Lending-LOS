package com.autolos.dealer.models;

import com.autolos.contracts.enums.DealerTier;
import com.autolos.dealer.domain.DealerProgramTerms;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record OnboardDealerRequest(
    @NotBlank @Size(max = 150)
    String legalBusinessName,

    @NotBlank @Size(max = 150)
    String dbaName,

    @NotBlank
    @Pattern(regexp = "^[A-Z0-9-]{8,20}$", message = "Invalid Tax ID / GSTIN / EIN format")
    String taxId,

    @NotBlank @Size(max = 40)
    String dealerLicenseNumber,

    @NotNull @Future(message = "Dealer license expiry date must be in the future")
    LocalDate licenseExpiryDate,

    @NotBlank @Pattern(regexp = "^[A-Z]{2}$", message = "State code must be 2 uppercase letters")
    String stateCode,

    DealerTier dealerTier,

    @NotNull @Valid
    AddRooftopRequest initialRooftop,

    @NotNull @Valid
    SettlementAccountSetupRequest settlementAccount,

    @Valid
    DealerProgramTerms customProgramTerms
) {}
