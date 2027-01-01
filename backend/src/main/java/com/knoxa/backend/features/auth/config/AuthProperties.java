package com.knoxa.backend.features.auth.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
		@NotNull
		Duration refreshExpiration,

		@NotBlank
		String cookieName,

		boolean cookieSecure,

		@NotBlank
		String cookieSameSite
) {
	public AuthProperties {
		if (refreshExpiration != null && (refreshExpiration.isZero() || refreshExpiration.isNegative())) {
			throw new IllegalArgumentException("app.auth.refresh-expiration must be positive");
		}
		if (cookieSameSite != null && "None".equalsIgnoreCase(cookieSameSite.strip()) && !cookieSecure) {
			throw new IllegalArgumentException(
					"app.auth.cookie-secure must be true when app.auth.cookie-same-site is None");
		}
	}
}
