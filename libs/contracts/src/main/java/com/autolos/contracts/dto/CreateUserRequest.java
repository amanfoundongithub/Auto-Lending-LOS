package com.autolos.contracts.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateUserRequest(

    @NotBlank
    @Email
    String email,

    @NotBlank
    @Size(min = 8)
    String temporaryPassword,

    @NotBlank
    String fullName,

    @NotEmpty
    List<String> roles,

    String dealerId,

    String rooftopId

) {}
