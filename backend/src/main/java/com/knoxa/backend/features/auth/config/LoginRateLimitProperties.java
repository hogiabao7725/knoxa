package com.knoxa.backend.features.auth.config;

import com.knoxa.backend.infra.ratelimit.RateLimitPolicy;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.auth.login-rate-limit")
public record LoginRateLimitProperties(
		@Min(1) int maxAttempts,
		@Min(1) int ipMaxAttempts,
		@NotNull Duration window
) {
	private static final String ACCOUNT_POLICY_NAME = "auth-login-account";
	private static final String IP_POLICY_NAME = "auth-login-ip";

	public LoginRateLimitProperties {
		if (window != null && (window.isZero() || window.isNegative())) {
			throw new IllegalArgumentException("app.auth.login-rate-limit.window must be positive");
		}
	}

	public RateLimitPolicy toAccountPolicy() {
		return new RateLimitPolicy(ACCOUNT_POLICY_NAME, maxAttempts, window);
	}

	public RateLimitPolicy toIpPolicy() {
		return new RateLimitPolicy(IP_POLICY_NAME, ipMaxAttempts, window);
	}
}
