package com.knoxa.backend.infra.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CaffeineRateLimiterTest {

	private CaffeineRateLimiter rateLimiter;

	@BeforeEach
	void setUp() {
		rateLimiter = new CaffeineRateLimiter(new RateLimitProperties(100));
	}

	@Test
	void tryAcquire_WhenAttemptsReachThreshold_ShouldBlockOnlyMatchingKeyAndPolicy() {
		RateLimitPolicy loginPolicy = new RateLimitPolicy("auth-login", 3, Duration.ofMinutes(15));
		RateLimitPolicy emailPolicy = new RateLimitPolicy("email-reset", 3, Duration.ofHours(1));

		assertThat(rateLimiter.tryAcquire(loginPolicy, "alice@example.com")).isTrue();
		assertThat(rateLimiter.tryAcquire(loginPolicy, "alice@example.com")).isTrue();
		assertThat(rateLimiter.tryAcquire(loginPolicy, "alice@example.com")).isTrue();
		assertThat(rateLimiter.tryAcquire(loginPolicy, "alice@example.com")).isFalse();

		assertThat(rateLimiter.tryAcquire(loginPolicy, "bob@example.com")).isTrue();
		assertThat(rateLimiter.tryAcquire(emailPolicy, "alice@example.com")).isTrue();
	}

	@Test
	void reset_WhenKeyBlocked_ShouldAllowImmediately() {
		RateLimitPolicy policy = new RateLimitPolicy("auth-login", 2, Duration.ofMinutes(15));
		assertThat(rateLimiter.tryAcquire(policy, "alice@example.com")).isTrue();
		assertThat(rateLimiter.tryAcquire(policy, "alice@example.com")).isTrue();
		assertThat(rateLimiter.tryAcquire(policy, "alice@example.com")).isFalse();

		rateLimiter.reset(policy, "alice@example.com");

		assertThat(rateLimiter.tryAcquire(policy, "alice@example.com")).isTrue();
	}

	@Test
	void policyConstructor_WhenInvalid_ShouldThrowIllegalArgumentException() {
		assertThatThrownBy(() -> new RateLimitPolicy(" ", 3, Duration.ofMinutes(1)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new RateLimitPolicy("auth-login", 0, Duration.ofMinutes(1)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new RateLimitPolicy("auth-login", 3, Duration.ZERO))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
