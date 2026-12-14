package com.autolos.contracts.new_deal;

import jakarta.validation.constraints.NotBlank;

public record DealerRecord(

    @NotBlank(message = "Dealer Id is required to attach to the record.")
    String dealerId,

    @NotBlank(message = "Branch code of the dealer is required.")
    String branchCode,

    @NotBlank(message = "Channel of deal initiation is required.")
    String channel,

    @NotBlank(message = "Sales person Id is required for reference.")
    String salesPersonId

) {}
