package com.autolos.contracts.dto;

public record FraudSignalDto(
    String ruleCode,
    String category,
    int scoreContribution,
    String description
) {}
