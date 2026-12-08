package com.autolos.logging;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;


public class CorrelationIdFilter implements Filter {

	public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
	public static final String MDC_KEY = "correlationId";

	private static final Logger LOGGER = LoggerFactory.getLogger(CorrelationIdFilter.class);

	@Override
	public void doFilter(
		ServletRequest request, 
		ServletResponse response, 
		FilterChain chain) throws IOException, ServletException {

		if (request instanceof HttpServletRequest httpRequest && response instanceof HttpServletResponse httpResponse) {
			String correlationId = httpRequest.getHeader(CORRELATION_ID_HEADER);
			if (correlationId == null || correlationId.isBlank()) {
				correlationId = UUID.randomUUID().toString();
				LOGGER.warn(
					"[CORRELATION FILTER] {} is not present in the headers; setting it to correlationId={}. Please consider passing one for reference.",
					CORRELATION_ID_HEADER, correlationId
				);
			}

			MDC.put(MDC_KEY, correlationId);
			httpResponse.setHeader(CORRELATION_ID_HEADER, correlationId);

			try {
				chain.doFilter(request, response);
			} finally {
				MDC.remove(MDC_KEY);
			}

		} else {
			chain.doFilter(request, response);
		}
		
	}
}
