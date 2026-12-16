package com.autolos.iam.controller;

import com.autolos.contracts.dto.*;
import com.autolos.iam.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/iam")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/magic-link")
    public ResponseEntity<MagicLinkIssuedResponse> issueMagicLink(@Valid @RequestBody MagicLinkIssueRequest request) {
        return ResponseEntity.ok(authService.issueSigningMagicLink(request));
    }

    @PostMapping("/magic-link/exchange")
    public ResponseEntity<TokenResponse> exchangeMagicLink(@Valid @RequestBody MagicLinkExchangeRequest request) {
        return ResponseEntity.ok(authService.exchangeMagicLink(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

}
