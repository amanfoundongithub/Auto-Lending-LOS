package com.autolos.contracts.dto;

import jakarta.validation.constraints.NotBlank;

public record MagicLinkExchangeRequest(
    @NotBlank
    String magicToken
) {}
