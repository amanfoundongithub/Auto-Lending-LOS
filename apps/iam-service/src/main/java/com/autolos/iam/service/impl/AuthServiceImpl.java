package com.autolos.iam.service.impl;

import com.autolos.contracts.dto.*;
import com.autolos.iam.domain.RefreshTokenDocument;
import com.autolos.iam.domain.SigningMagicLinkDocument;
import com.autolos.iam.domain.UserAccountDocument;
import com.autolos.iam.repository.RefreshTokenRepository;
import com.autolos.iam.repository.SigningMagicLinkRepository;
import com.autolos.iam.repository.UserAccountRepository;
import com.autolos.iam.service.AuthService;
import com.autolos.iam.service.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String BEARER_TYPE = "Bearer";

    private final UserAccountRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SigningMagicLinkRepository magicLinkRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Value("${borrower-portal.base-url}")
    private String borrowerBaseUrl;

    @Override
    public TokenResponse login(LoginRequest request) {
        UserAccountDocument user = userRepository.findByEmailIgnoreCase(request.email())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String accessToken = jwtTokenProvider.mintStaffAccessToken(user);
        String rawRefreshToken = issueRefreshToken(user.getUserId());

        return new TokenResponse(
            accessToken,
            rawRefreshToken,
            BEARER_TYPE,
            jwtTokenProvider.getAccessTokenTtlSeconds(),
            toSummary(user, null)
        );
    }

    @Override
    public TokenResponse refresh(RefreshTokenRequest request) {
        String hash = sha256(request.refreshToken());
        RefreshTokenDocument stored = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired or revoked");
        }

        UserAccountDocument user = userRepository.findById(stored.getUserId())
            .filter(UserAccountDocument::isActive)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account inactive"));

        // Rotate refresh token
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        String newAccessToken = jwtTokenProvider.mintStaffAccessToken(user);
        String newRefreshToken = issueRefreshToken(user.getUserId());

        return new TokenResponse(
            newAccessToken,
            newRefreshToken,
            BEARER_TYPE,
            jwtTokenProvider.getAccessTokenTtlSeconds(),
            toSummary(user, null)
        );
    }

    @Override
    public MagicLinkIssuedResponse issueSigningMagicLink(MagicLinkIssueRequest request) {
        String rawToken = generateOpaqueToken();
        Instant expiresAt = Instant.now().plus(24, ChronoUnit.HOURS);

        SigningMagicLinkDocument link = SigningMagicLinkDocument.builder()
            .magicLinkId("MLK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
            .tokenHash(sha256(rawToken))
            .applicationId(request.applicationId())
            .customerId(request.customerId())
            .applicantRole(request.applicantRole())
            .recipientEmail(request.recipientEmail())
            .expiresAt(expiresAt)
            .revoked(false)
            .build();

        magicLinkRepository.save(link);

        String signingUrl = String.format("%s/sign/%s?token=%s",
            borrowerBaseUrl, request.applicationId(), rawToken);

        return new MagicLinkIssuedResponse(
            link.getMagicLinkId(),
            link.getApplicationId(),
            signingUrl,
            expiresAt
        );
    }

    @Override
    public TokenResponse exchangeMagicLink(MagicLinkExchangeRequest request) {
        String hash = sha256(request.magicToken());
        SigningMagicLinkDocument link = magicLinkRepository.findByTokenHash(hash)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid signing link"));

        if (link.isRevoked() || link.getExpiresAt().isBefore(Instant.now()) || link.getRedeemedAt() != null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Signing link expired or revoked");
        }

        // Mark redeemed (allows re-exchange within active session or enforce single-use)
        link.setRedeemedAt(Instant.now());
        magicLinkRepository.save(link);

        String borrowerJwt = jwtTokenProvider.mintBorrowerSigningToken(link);

        UserPrincipalSummary summary = new UserPrincipalSummary(
            link.getCustomerId(),
            link.getRecipientEmail(),
            "Borrower (" + link.getApplicantRole() + ")",
            List.of("BORROWER_ESIGN"),
            null,
            null,
            link.getApplicationId()
        );

        return new TokenResponse(
            borrowerJwt,
            null,
            BEARER_TYPE,
            jwtTokenProvider.getBorrowerSignTtlSeconds(),
            summary
        );
    }

    @Override
    public String issueRefreshToken(String userId) {
        String raw = generateOpaqueToken();
        RefreshTokenDocument doc = RefreshTokenDocument.builder()
            .tokenId("RFT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
            .tokenHash(sha256(raw))
            .userId(userId)
            .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
            .revoked(false)
            .build();
        refreshTokenRepository.save(doc);
        return raw;
    }

    @Override
    public void logout(RefreshTokenRequest request) {
        String hash = sha256(request.refreshToken());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Override
    public void revokeAllUserSessions(String userId) {
        List<RefreshTokenDocument> activeTokens = refreshTokenRepository.findAllByUserIdAndRevokedFalse(userId);
        if (!activeTokens.isEmpty()) {
            activeTokens.forEach(t -> t.setRevoked(true));
            refreshTokenRepository.saveAll(activeTokens);
        }
    }

    private UserPrincipalSummary toSummary(UserAccountDocument user, String scopedAppId) {
        return new UserPrincipalSummary(
            user.getUserId(),
            user.getEmail(),
            user.getFullName(),
            user.getRoles(),
            user.getDealerId(),
            user.getRooftopId(),
            scopedAppId
        );
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
