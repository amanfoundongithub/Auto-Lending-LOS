package com.autolos.gateway.filters;

import com.autolos.gateway.models.AuthenticatedUser;
import com.autolos.gateway.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATTR_USER_ID = "gateway.userId";
    public static final String ATTR_USER_ROLES = "gateway.userRoles";

    @Value("${jwt.enabled:false}")
    private boolean enabled;

    @Value("${jwt.public-paths}")
    private List<String> publicPaths;

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return jwtService.getExcludedPaths().stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain) throws ServletException, IOException {

        // TODO: Map the uri and compare for reference
        if(enabled) {

            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                reject(response, "Missing or invalid Authorization header");
                return;
            }

            String token = authHeader.substring(7).trim();
            Optional<AuthenticatedUser> userOpt = jwtService.validate(token);

            if (userOpt.isEmpty()) {
                reject(response, "Invalid or expired JWT token");
                return;
            }

            AuthenticatedUser user = userOpt.get();
            request.setAttribute(ATTR_USER_ID, user.userId());
            if (user.roles() != null) {
                request.setAttribute(ATTR_USER_ROLES, user.roles());
            }
        }

        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }


}
