package com.autolos.iam.service.impl;

import com.autolos.contracts.dto.UserPrincipalSummary;
import com.autolos.iam.service.UserManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserManagementServiceImpl implements UserManagementService {

    @Override
    public List<UserPrincipalSummary> listUsers(String dealerId) {
        return List.of();
    }

    @Override
    public UserPrincipalSummary getUser(String userId) {
        return null;
    }

    @Override
    public UserPrincipalSummary createUser(String email, String rawPassword, String fullName, List<String> roles, String dealerId, String rooftopId) {
        return null;
    }

    @Override
    public UserPrincipalSummary updateUserAccess(String userId, List<String> roles, String dealerId, String rooftopId, boolean active) {
        return null;
    }

    @Override
    public void changePassword(String userId, String currentPassword, String newPassword) {

    }

    @Override
    public List<String> normalizeAndValidateRoles(List<String> rawRoles, String dealerId) {
        return List.of();
    }

}
