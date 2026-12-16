package com.autolos.iam.service;

import com.autolos.contracts.dto.ChangePasswordRequest;
import com.autolos.contracts.dto.CreateUserRequest;
import com.autolos.contracts.dto.UpdateUserAccessRequest;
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
    UserPrincipalSummary createUser(CreateUserRequest request);

    UserPrincipalSummary updateUserAccess(
        String userId,
        List<String> roles,
        String dealerId,
        String rooftopId,
        boolean active);
    UserPrincipalSummary updateUserAccess(String userId, UpdateUserAccessRequest request);

    void changePassword(String userId, String currentPassword, String newPassword);
    void changePassword(String userId, ChangePasswordRequest request);

    List<String> normalizeAndValidateRoles(List<String> rawRoles, String dealerId);

}
