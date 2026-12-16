package com.autolos.contracts.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(

    @NotBlank
    String refreshToken

){}
