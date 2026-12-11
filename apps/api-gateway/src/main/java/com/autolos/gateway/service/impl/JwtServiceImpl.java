package com.autolos.gateway.service.impl;

import com.autolos.gateway.models.AuthenticatedUser;
import com.autolos.gateway.properties.JwtProperties;
import com.autolos.gateway.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

@Service
public class JwtServiceImpl implements JwtService {

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtServiceImpl(JwtProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.getSecretKey().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Optional<AuthenticatedUser> validate(String token) {

        if(token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

            String userId = claims.getSubject();
            if (userId == null || userId.isBlank()) {
                return Optional.empty();
            }

            Object rolesClaim = claims.get("roles");
            String roles = rolesClaim != null ? rolesClaim.toString() : null;

            return Optional.of(new AuthenticatedUser(userId, roles, claims));
        } catch (JwtException | IllegalArgumentException _) {
            return Optional.empty();
        }
    }

    @Override
    public List<String> getExcludedPaths() {
        return properties.getPublicPaths();
    }


}
