package com.autolos.application.models;

public record SignContractRequest(
    String signerRole,
    String signerName,
    String ipAddress
) {}
