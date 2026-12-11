package com.autolos.gateway.controller;

import com.autolos.gateway.config.GatewayRouteProperties;
import com.autolos.gateway.service.RateLimiterService;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
public class DynamicProxyController {

	private final RestClient restClient;
	private final List<GatewayRouteProperties.RouteDefinition> sortedRoutes;
    private final RateLimiterService rateLimiterService;

	public DynamicProxyController(
        RestClient restClient,
        GatewayRouteProperties properties,
        RateLimiterService rateLimiterService
    ) {
		this.restClient = restClient;
        this.rateLimiterService = rateLimiterService;

		this.sortedRoutes = properties.getRoutes().stream().sorted(Comparator
				.comparingInt((GatewayRouteProperties.RouteDefinition r) -> r.getPathPrefix().length()).reversed())
				.toList();

	}

	@RequestMapping("/**")
	public ResponseEntity<byte[]> handleRequest(
        HttpMethod method,
        HttpServletRequest request,
        @RequestBody(required = false) byte[] body) {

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
			if (!headerName.equalsIgnoreCase("host") && !headerName.equalsIgnoreCase("content-length")) {
				headers.addAll(headerName, Collections.list(request.getHeaders(headerName)));
			}
		}

		// 3. Dispatch and stream response
		try {
			RestClient.RequestBodySpec requestSpec = restClient.method(method).uri(URI.create(destinationUrl))
					.headers(h -> h.addAll(headers));

			if (body != null && body.length > 0) {
				requestSpec.body(body);
			}

			return requestSpec.exchange((clientRequest, clientResponse) -> {
				HttpHeaders responseHeaders = new HttpHeaders();
				clientResponse.getHeaders().forEach((headerName, headerValues) -> {
					// Strip hop-by-hop headers that conflict with Spring MVC's response streaming
					if (!headerName.equalsIgnoreCase(HttpHeaders.TRANSFER_ENCODING)
							&& !headerName.equalsIgnoreCase(HttpHeaders.CONNECTION)
							&& !headerName.equalsIgnoreCase(HttpHeaders.CONTENT_LENGTH)) {
						responseHeaders.addAll(headerName, headerValues);
					}
				});

				byte[] responseBody = clientResponse.getBody().readAllBytes();
				return new ResponseEntity<>(responseBody, responseHeaders, clientResponse.getStatusCode());
			});
		} catch (RestClientResponseException ex) {
			HttpHeaders errorHeaders = new HttpHeaders();
			ex.getResponseHeaders().forEach((headerName, headerValues) -> {
				if (!headerName.equalsIgnoreCase(HttpHeaders.TRANSFER_ENCODING)
						&& !headerName.equalsIgnoreCase(HttpHeaders.CONNECTION)
						&& !headerName.equalsIgnoreCase(HttpHeaders.CONTENT_LENGTH)) {
					errorHeaders.addAll(headerName, headerValues);
				}
			});

			return ResponseEntity.status(ex.getStatusCode()).headers(errorHeaders)
					.body(ex.getResponseBodyAsByteArray());

		} catch (Exception ex) {
			return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
					.body(("Gateway forwarding failure: " + ex.getMessage()).getBytes());
		}
	}
}
