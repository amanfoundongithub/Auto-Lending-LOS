package com.autolos.contracts.dto;

import com.autolos.contracts.enums.CustomerRelationshipType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LinkRelationshipsRequest(
    @NotBlank String primaryCustomerId,
    @NotBlank String applicationId,
    @NotEmpty List<@NotNull @Valid LinkEntry> coApplicants
) {
    public record LinkEntry(
        @NotBlank String coCustomerId,
        @NotNull CustomerRelationshipType relationshipType
    ) {}
}
