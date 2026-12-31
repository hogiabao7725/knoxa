package com.knoxa.backend.infra.security.jwt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
		@NotBlank String secret,
		@NotNull Duration accessExpiration) {

	public JwtProperties {
		if (accessExpiration != null && (accessExpiration.isZero() || accessExpiration.isNegative())) {
			throw new IllegalArgumentException("app.jwt.access-expiration must be positive");
		}
	}
}
