package com.autolos.iam.service.impl;

import com.autolos.contracts.dto.ChangePasswordRequest;
import com.autolos.contracts.dto.CreateUserRequest;
import com.autolos.contracts.dto.UpdateUserAccessRequest;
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
import java.util.UUID;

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
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered: " + email);
        }

        List<String> normalizedRoles = normalizeAndValidateRoles(roles, dealerId);

        UserAccountDocument created = UserAccountDocument.builder()
            .userId("USR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
            .email(email.trim().toLowerCase())
            .passwordHash(passwordEncoder.encode(rawPassword))
            .fullName(fullName.trim())
            .roles(normalizedRoles)
            .dealerId(dealerId)
            .rooftopId(rooftopId)
            .active(true)
            .build();

        return toSummary(userRepository.save(created));
    }

    @Override
    public UserPrincipalSummary createUser(CreateUserRequest request) {
        return createUser(
            request.email(),
            request.temporaryPassword(),
            request.fullName(),
            request.roles(),
            request.dealerId(),
            request.rooftopId()
        );
    }

    @Override
    public UserPrincipalSummary updateUserAccess(String userId, List<String> roles, String dealerId, String rooftopId, boolean active) {
        UserAccountDocument user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));

        List<String> normalizedRoles = normalizeAndValidateRoles(roles, dealerId);

        user.setRoles(normalizedRoles);
        user.setDealerId(dealerId);
        user.setRooftopId(rooftopId);
        user.setActive(active);

        UserAccountDocument saved = userRepository.save(user);

        if (!active) {
            authService.revokeAllUserSessions(userId);
        }

        return toSummary(saved);
    }

    @Override
    public UserPrincipalSummary updateUserAccess(String userId, UpdateUserAccessRequest request) {
        return updateUserAccess(
            userId,
            request.roles(),
            request.dealerId(),
            request.rooftopId(),
            request.active()
        );
    }

    @Override
    public void changePassword(String userId, String currentPassword, String newPassword) {
        UserAccountDocument user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        authService.revokeAllUserSessions(userId);
    }

    @Override
    public void changePassword(String userId, ChangePasswordRequest request) {
        changePassword(userId, request.currentPassword(), request.newPassword());
    }

    @Override
    public List<String> normalizeAndValidateRoles(List<String> rawRoles, String dealerId) {
        List<String> normalized = rawRoles.stream()
            .map(r -> r.trim().toUpperCase())
            .distinct()
            .toList();

        for (String role : normalized) {
            if (!VALID_ROLES.contains(role)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported role: " + role);
            }
        }

        boolean hasDealerRole = normalized.stream().anyMatch(DEALER_SCOPED_ROLES::contains);
        if (hasDealerRole && (dealerId == null || dealerId.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "dealerId is required for DEALER_SALES or DEALER_FI roles");
        }

        return normalized;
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
