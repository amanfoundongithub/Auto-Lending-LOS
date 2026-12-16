package com.autolos.iam.controller;

import com.autolos.contracts.dto.ChangePasswordRequest;
import com.autolos.contracts.dto.CreateUserRequest;
import com.autolos.contracts.dto.UpdateUserAccessRequest;
import com.autolos.contracts.dto.UserPrincipalSummary;
import com.autolos.iam.service.AuthService;
import com.autolos.iam.service.UserManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/iam/users")
@RequiredArgsConstructor
public class UserManagementController {

    private final UserManagementService userManagementService;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<List<UserPrincipalSummary>> listUsers(
        @RequestParam(required = false) String dealerId) {
        return ResponseEntity.ok(userManagementService.listUsers(dealerId));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserPrincipalSummary> getUser(@PathVariable String userId) {
        return ResponseEntity.ok(userManagementService.getUser(userId));
    }

    @PostMapping
    public ResponseEntity<UserPrincipalSummary> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(userManagementService.createUser(request));
    }

    @PatchMapping("/{userId}/access")
    public ResponseEntity<UserPrincipalSummary> updateUserAccess(
        @PathVariable String userId,
        @Valid @RequestBody UpdateUserAccessRequest request) {
        return ResponseEntity.ok(userManagementService.updateUserAccess(userId, request));
    }

    @PostMapping("/{userId}/password")
    public ResponseEntity<Void> changePassword(
        @PathVariable String userId,
        @Valid @RequestBody ChangePasswordRequest request) {
        userManagementService.changePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{userId}/revoke-sessions")
    public ResponseEntity<Void> revokeSessions(@PathVariable String userId) {
        authService.revokeAllUserSessions(userId);
        return ResponseEntity.noContent().build();
    }

}
