package com.autolos.iam.service;

import com.autolos.contracts.dto.*;

public interface AuthService {

    TokenResponse login(LoginRequest request);
    TokenResponse refresh(RefreshTokenRequest request);

    MagicLinkIssuedResponse issueSigningMagicLink(MagicLinkIssueRequest request);
    TokenResponse exchangeMagicLink(MagicLinkExchangeRequest request);

    String issueRefreshToken(String userId);

    void logout(RefreshTokenRequest request);
    void revokeAllUserSessions(String userId);

}
