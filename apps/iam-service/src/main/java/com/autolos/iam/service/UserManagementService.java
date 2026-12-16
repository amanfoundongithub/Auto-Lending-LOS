package com.autolos.iam.service;

import com.autolos.contracts.dto.UserPrincipalSummary;

import java.util.List;

public interface UserManagementService {

    List<UserPrincipalSummary> listUsers(String dealerId);

    UserPrincipalSummary getUser(String userId);

    UserPrincipalSummary createUser(
        String email,
        String rawPassword,
        String fullName,
        List<String> roles,
        String dealerId,
        String rooftopId);

    UserPrincipalSummary updateUserAccess(
        String userId,
        List<String> roles,
        String dealerId,
        String rooftopId,
        boolean active);

    void changePassword(String userId, String currentPassword, String newPassword);

    List<String> normalizeAndValidateRoles(List<String> rawRoles, String dealerId);

}
