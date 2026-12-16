package com.autolos.contracts.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record UpdateUserAccessRequest(

    @NotEmpty
    List<String> roles,

    String dealerId,

    String rooftopId,

    boolean active

) {}
