package com.knoxa.backend.features.auth.controller;

import com.knoxa.backend.features.auth.config.AuthProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component
class RefreshCookieHelper {

	private static final String AUTH_COOKIE_SUFFIX = "/auth";

	private final AuthProperties authProperties;
	private final String cookiePath;

	RefreshCookieHelper(
			AuthProperties authProperties,
			@Value("${server.servlet.context-path:}") String contextPath) {
		this.authProperties = authProperties;
		this.cookiePath = buildCookiePath(contextPath);
	}

	ResponseCookie createCookie(String rawRefreshToken) {
		return ResponseCookie.from(authProperties.cookieName(), rawRefreshToken)
				.httpOnly(true)
				.secure(authProperties.cookieSecure())
				.sameSite(authProperties.cookieSameSite())
				.path(cookiePath)
				.maxAge(authProperties.refreshExpiration())
				.build();
	}

	ResponseCookie clearCookie() {
		return ResponseCookie.from(authProperties.cookieName(), "")
				.httpOnly(true)
				.secure(authProperties.cookieSecure())
				.sameSite(authProperties.cookieSameSite())
				.path(cookiePath)
				.maxAge(0)
				.build();
	}

	String extractRawToken(HttpServletRequest request) {
		Cookie cookie = WebUtils.getCookie(request, authProperties.cookieName());
		return cookie != null ? cookie.getValue() : null;
	}

	private static String buildCookiePath(String contextPath) {
		if (contextPath == null || contextPath.isBlank() || "/".equals(contextPath.strip())) {
			return AUTH_COOKIE_SUFFIX;
		}
		String normalized = contextPath.strip();
		while (normalized.endsWith("/")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		if (!normalized.startsWith("/")) {
			normalized = "/" + normalized;
		}
		return normalized + AUTH_COOKIE_SUFFIX;
	}
}
