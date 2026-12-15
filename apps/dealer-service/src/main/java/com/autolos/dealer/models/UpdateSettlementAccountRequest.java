package com.autolos.dealer.models;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateSettlementAccountRequest(
    @NotNull @Valid
    SettlementAccountSetupRequest newAccount,

    @NotBlank @Size(min = 10, max = 500)
    String changeReason
) {}
