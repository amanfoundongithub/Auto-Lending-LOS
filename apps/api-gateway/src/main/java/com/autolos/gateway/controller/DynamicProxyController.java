package com.autolos.gateway.controller;

import com.autolos.gateway.filters.JwtAuthFilter;
import com.autolos.gateway.properties.GatewayRouteProperties;
import com.autolos.gateway.service.RateLimiterService;
import io.github.bucket4j.ConsumptionProbe;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.servlet.http.HttpServletRequest;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
public class DynamicProxyController {

    private static final int MAX_PAYLOAD_BYTES = 10 * 1024 * 1024; // 10 MB

	private final RestClient restClient;
	private final List<GatewayRouteProperties.RouteDefinition> sortedRoutes;
    private final RateLimiterService rateLimiterService;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

	public DynamicProxyController(
        RestClient restClient,
        GatewayRouteProperties properties,
        RateLimiterService rateLimiterService,
        CircuitBreakerRegistry circuitBreakerRegistry
    ) {
		this.restClient = restClient;
        this.rateLimiterService = rateLimiterService;
        this.circuitBreakerRegistry = circuitBreakerRegistry;

		this.sortedRoutes = properties.getRoutes().stream().sorted(Comparator
				.comparingInt((GatewayRouteProperties.RouteDefinition r) -> r.getPathPrefix().length()).reversed())
				.toList();

	}

	@RequestMapping("/**")
	public ResponseEntity<byte[]> handleRequest(
        HttpMethod method,
        HttpServletRequest request,
        @RequestBody(required = false) byte[] body) {

        // Body size check
        if(body != null && body.length > MAX_PAYLOAD_BYTES) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body("Request body exceeds the maximum size of payload (10MB)".getBytes());
        }

        // Rate limiter block
        ConsumptionProbe probe = rateLimiterService.tryConsume(request);
        if(!probe.isConsumed()) {
            long waitSeconds = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("X-Rate-Limiter-Retry-After-Seconds", String.valueOf(waitSeconds))
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(waitSeconds))
                .body("Rate limit exceeded. Plz try again later!".getBytes());
        }

		String requestUri = request.getRequestURI();

		// 1. Resolve matching target service from YAML definitions
		Optional<GatewayRouteProperties.RouteDefinition> matchingRoute = sortedRoutes.stream()
				.filter(route -> requestUri.startsWith(route.getPathPrefix())).findFirst();

		if (matchingRoute.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(("No gateway route configured for path: " + requestUri).getBytes());
		}

		String targetBaseUri = matchingRoute.get().getTargetUri();
		String queryString = request.getQueryString();
		String destinationUrl = targetBaseUri + requestUri + (queryString != null ? "?" + queryString : "");

		// 2. Propagate inbound HTTP headers (excluding connection/hop-by-hop headers)
		HttpHeaders headers = new HttpHeaders();
		Enumeration<String> headerNames = request.getHeaderNames();
		while (headerNames.hasMoreElements()) {

			String headerName = headerNames.nextElement();
            String lowerName = headerName.toLowerCase();

            if (!lowerName.equals("host")
                && !lowerName.equals("content-length")
                && !lowerName.startsWith("x-user-")) {
                headers.addAll(headerName, Collections.list(request.getHeaders(headerName)));
            }

		}

        Object verifiedUserId = request.getAttribute(JwtAuthFilter.ATTR_USER_ID);
        if (verifiedUserId != null) {
            headers.set("X-User-Id", verifiedUserId.toString());
        }

        Object verifiedRoles = request.getAttribute(JwtAuthFilter.ATTR_USER_ROLES);
        if (verifiedRoles != null) {
            headers.set("X-User-Roles", verifiedRoles.toString());
        }

        String existingForwardedFor = request.getHeader("X-Forwarded-For");
        String clientIp = request.getRemoteAddr();
        headers.set("X-Forwarded-For",
            existingForwardedFor != null && !existingForwardedFor.isBlank()
                ? existingForwardedFor + ", " + clientIp
                : clientIp);
        headers.set("X-Forwarded-Proto", request.getScheme());
        if (request.getServerName() != null) {
            headers.set("X-Forwarded-Host", request.getServerName());
        }

        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(matchingRoute.get().getPathPrefix());

        try {
            return circuitBreaker.executeCallable(() -> {
                RestClient.RequestBodySpec requestSpec = restClient.method(method)
                    .uri(URI.create(destinationUrl))
                    .headers(h -> h.addAll(headers));

                if (body != null && body.length > 0) {
                    requestSpec.body(body);
                }

                return requestSpec.exchange((clientRequest, clientResponse) -> {

                    if (clientResponse.getStatusCode().is5xxServerError()) {
                        throw new RestClientResponseException(
                            "Downstream 5xx error",
                            clientResponse.getStatusCode(),
                            clientResponse.getStatusText(),
                            clientResponse.getHeaders(),
                            clientResponse.getBody().readAllBytes(),
                            null);
                    }

                    HttpHeaders responseHeaders = filterResponseHeaders(clientResponse.getHeaders());
                    responseHeaders.add("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));

                    byte[] responseBody = clientResponse.getBody().readAllBytes();
                    return new ResponseEntity<>(responseBody, responseHeaders, clientResponse.getStatusCode());
                });
            });

        } catch (CallNotPermittedException _) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "15")
                .body(("Service temporarily unavailable for route: " + matchingRoute.get().getPathPrefix()).getBytes());

        } catch (RestClientResponseException ex) {
            HttpHeaders errorHeaders = filterResponseHeaders(ex.getResponseHeaders());
            return ResponseEntity.status(ex.getStatusCode())
                .headers(errorHeaders)
                .body(ex.getResponseBodyAsByteArray());

        } catch (ResourceAccessException ex) {
            if (ex.getCause() instanceof SocketTimeoutException) {
                return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                    .body("Downstream service timed out.".getBytes());
            }
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(("Downstream service unreachable: " + ex.getMessage()).getBytes());

        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(("Gateway forwarding failure: " + ex.getMessage()).getBytes());
        }
	}

    private HttpHeaders filterResponseHeaders(HttpHeaders source) {
        HttpHeaders filtered = new HttpHeaders();
        if (source != null) {
            source.forEach((headerName, headerValues) -> {
                String lower = headerName.toLowerCase();
                if (!lower.equals("transfer-encoding")
                    && !lower.equals("connection")
                    && !lower.equals("content-length")
                    && !lower.equals("server")
                    && !lower.equals("x-powered-by")
                    && !lower.startsWith("access-control-")) {
                    filtered.addAll(headerName, headerValues);
                }
            });
        }
        return filtered;
    }

}
