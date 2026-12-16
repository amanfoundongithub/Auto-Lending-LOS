package com.autolos.iam.service.impl;

import com.autolos.contracts.dto.UserPrincipalSummary;
import com.autolos.iam.domain.UserAccountDocument;
import com.autolos.iam.repository.UserAccountRepository;
import com.autolos.iam.service.AuthService;
import com.autolos.iam.service.UserManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserManagementServiceImpl implements UserManagementService {

    private static final Set<String> VALID_ROLES = Set.of(
        "DEALER_SALES",
        "DEALER_FI",
        "UNDERWRITER",
        "SENIOR_UW",
        "FUNDER_OPS",
        "SYSTEM_ADMIN"
    );

    private static final Set<String> DEALER_SCOPED_ROLES = Set.of("DEALER_SALES", "DEALER_FI");

    private final UserAccountRepository userRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public List<UserPrincipalSummary> listUsers(String dealerId) {
        List<UserAccountDocument> users = (dealerId != null && !dealerId.isBlank())
            ? userRepository.findAllByDealerId(dealerId)
            : userRepository.findAll();

        return users.stream().map(this::toSummary).toList();
    }

    @Override
    public UserPrincipalSummary getUser(String userId) {
        return userRepository.findById(userId)
            .map(this::toSummary)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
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

    private UserPrincipalSummary toSummary(UserAccountDocument user) {
        return new UserPrincipalSummary(
            user.getUserId(),
            user.getEmail(),
            user.getFullName(),
            user.getRoles(),
            user.getDealerId(),
            user.getRooftopId(),
            null
        );
    }

}
