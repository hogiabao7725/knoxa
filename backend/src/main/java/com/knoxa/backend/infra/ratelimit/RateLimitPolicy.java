package com.knoxa.backend.infra.ratelimit;

import java.time.Duration;

public record RateLimitPolicy(
		String name,

		int maxAttempts,

		Duration window
) {
	public RateLimitPolicy {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Rate limit policy name must not be blank");
		}
		if (maxAttempts < 1) {
			throw new IllegalArgumentException("Rate limit maxAttempts must be at least 1");
		}
		if (window == null || window.isZero() || window.isNegative()) {
			throw new IllegalArgumentException("Rate limit window must be positive");
		}
	}
}
