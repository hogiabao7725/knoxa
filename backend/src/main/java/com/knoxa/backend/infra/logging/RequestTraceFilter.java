package com.knoxa.backend.infra.logging;

import com.knoxa.backend.common.logging.TraceConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@NullMarked
public class RequestTraceFilter extends OncePerRequestFilter {

	private static final Pattern TRACE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain
	) throws ServletException, IOException {
		String traceId = resolveTraceId(request);
		MDC.put(TraceConstants.TRACE_ID_MDC_KEY, traceId);
		response.setHeader(TraceConstants.TRACE_ID_HEADER, traceId);

		long startNanos = System.nanoTime();
		try {
			filterChain.doFilter(request, response);
		} finally {
			long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
			logAccess(request, response.getStatus(), durationMs);
			MDC.remove(TraceConstants.TRACE_ID_MDC_KEY);
		}
	}

	private String resolveTraceId(HttpServletRequest request) {
		String incoming = request.getHeader(TraceConstants.TRACE_ID_HEADER);
		if (incoming != null && TRACE_ID_PATTERN.matcher(incoming).matches()) {
			return incoming;
		}
		return UUID.randomUUID().toString();
	}

	private void logAccess(HttpServletRequest request, int status, long durationMs) {
		String method = request.getMethod();
		String uri = request.getRequestURI();
		if (isQuietPath(request.getServletPath())) {
			log.debug("HTTP {} {} -> {} ({} ms)", method, uri, status, durationMs);
			return;
		}
		log.info("HTTP {} {} -> {} ({} ms)", method, uri, status, durationMs);
	}

	private boolean isQuietPath(String servletPath) {
		return servletPath.startsWith("/swagger-ui") || servletPath.startsWith("/v3/api-docs");
	}
}
