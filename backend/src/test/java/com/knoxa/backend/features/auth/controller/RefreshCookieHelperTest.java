package com.knoxa.backend.features.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.knoxa.backend.features.auth.config.AuthProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

class RefreshCookieHelperTest {

	@Test
	void createCookie_ShouldSetSecurityAttributesAndAuthPath() {
		AuthProperties properties =
				new AuthProperties(Duration.ofDays(7), "refresh_token", true, "Lax");
		RefreshCookieHelper helper = new RefreshCookieHelper(properties, "/api/v1");

		ResponseCookie cookie = helper.createCookie("sample-value");

		assertThat(cookie.getName()).isEqualTo("refresh_token");
		assertThat(cookie.getValue()).isEqualTo("sample-value");
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.isSecure()).isTrue();
		assertThat(cookie.getSameSite()).isEqualTo("Lax");
		assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
		assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(7));
	}
}
