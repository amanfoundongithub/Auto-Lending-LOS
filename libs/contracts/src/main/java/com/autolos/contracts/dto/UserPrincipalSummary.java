package com.autolos.contracts.dto;

import java.util.List;

public record UserPrincipalSummary(
    String userId,
    String email,
    String fullName,
    List<String> roles,
    String dealerId,
    String rooftopId,
    String scopedApplicationId
) {}
