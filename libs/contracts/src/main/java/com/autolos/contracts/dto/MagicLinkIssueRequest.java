package com.autolos.contracts.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record MagicLinkIssueRequest(

    @NotBlank
    String applicationId,

    @NotBlank
    String customerId,

    @NotBlank
    String applicantRole,

    @NotBlank
    @Email
    String recipientEmail

) {
}
