package com.autolos.iam.service.impl;

import com.autolos.iam.domain.SigningMagicLinkDocument;
import com.autolos.iam.domain.UserAccountDocument;
import com.autolos.iam.service.JwtTokenProvider;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtTokenProviderImpl implements JwtTokenProvider {

    private final SecretKey signingKey;
    private final long accessTokenTtlMinutes;
    private final long borrowerSignTtlMinutes;

    public JwtTokenProviderImpl(
        @Value("${security.jwt.secret}") String secret,
        @Value("${security.jwt.access-ttl-minutes:60}") long accessTokenTtlMinutes,
        @Value("${security.jwt.borrower-sign-ttl-minutes:30}") long borrowerSignTtlMinutes
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtlMinutes = accessTokenTtlMinutes;
        this.borrowerSignTtlMinutes = borrowerSignTtlMinutes;
    }

    @Override
    public String mintStaffAccessToken(UserAccountDocument user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessTokenTtlMinutes, ChronoUnit.MINUTES);

        var builder = Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(user.getUserId())
            .claim("email", user.getEmail())
            .claim("fullName", user.getFullName())
            .claim("roles", user.getRoles())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry));

        if (user.getDealerId() != null) {
            builder.claim("dealerId", user.getDealerId());
        }
        if (user.getRooftopId() != null) {
            builder.claim("rooftopId", user.getRooftopId());
        }

        return builder.signWith(signingKey).compact();
    }

    @Override
    public String mintBorrowerSigningToken(SigningMagicLinkDocument link) {
        Instant now = Instant.now();
        Instant expiry = now.plus(borrowerSignTtlMinutes, ChronoUnit.MINUTES);

        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(link.getCustomerId())
            .claim("email", link.getRecipientEmail())
            .claim("roles", List.of("BORROWER_ESIGN"))
            .claim("applicationId", link.getApplicationId())
            .claim("applicantRole", link.getApplicantRole())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(signingKey)
            .compact();
    }

    @Override
    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlMinutes * 60;
    }

    @Override
    public long getBorrowerSignTtlSeconds() {
        return borrowerSignTtlMinutes * 60;
    }
}
