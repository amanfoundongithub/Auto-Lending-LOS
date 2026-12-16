package com.autolos.iam.service.impl;

import com.autolos.contracts.dto.*;
import com.autolos.iam.repository.RefreshTokenRepository;
import com.autolos.iam.repository.SigningMagicLinkRepository;
import com.autolos.iam.repository.UserAccountRepository;
import com.autolos.iam.service.AuthService;
import com.autolos.iam.service.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserAccountRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SigningMagicLinkRepository magicLinkRepository;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${borrower-portal.base-url}")
    private String borrowerBaseUrl;

    @Override
    public TokenResponse login(LoginRequest request) {
        return null;
    }

    @Override
    public TokenResponse refresh(RefreshTokenRequest request) {
        return null;
    }

    @Override
    public MagicLinkIssuedResponse issueSigningMagicLink(MagicLinkIssueRequest request) {
        return null;
    }

    @Override
    public TokenResponse exchangeMagicLink(MagicLinkExchangeRequest request) {
        return null;
    }

    @Override
    public String issueRefreshToken(String userId) {
        return "";
    }
}
