package com.knoxa.backend.features.auth.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class AuthPropertiesTest {

	@Test
	void constructor_WhenSameSiteNoneAndCookieInsecure_ShouldThrowIllegalArgumentException() {
		assertThatThrownBy(() -> new AuthProperties(Duration.ofDays(7), "refresh_token", false, "None"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("app.auth.cookie-secure must be true when app.auth.cookie-same-site is None");
	}

	@Test
	void constructor_WhenSameSiteNoneAndCookieSecure_ShouldSucceed() {
		assertThatCode(() -> new AuthProperties(Duration.ofDays(7), "refresh_token", true, "None"))
				.doesNotThrowAnyException();
	}
}
