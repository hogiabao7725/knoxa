package com.knoxa.backend.features.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.knoxa.backend.features.auth.config.AuthProperties;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;

class RefreshCookieHelperTest {

	private RefreshCookieHelper helper;

	@BeforeEach
	void setUp() {
		AuthProperties properties =
				new AuthProperties(Duration.ofDays(7), "refresh_token", true, "Lax");
		helper = new RefreshCookieHelper(properties, "/api/v1");
	}

	@Test
	void createCookie_ShouldSetSecurityAttributesAndAuthPath() {
		ResponseCookie cookie = helper.createCookie("sample-value");

		assertThat(cookie.getName()).isEqualTo("refresh_token");
		assertThat(cookie.getValue()).isEqualTo("sample-value");
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.isSecure()).isTrue();
		assertThat(cookie.getSameSite()).isEqualTo("Lax");
		assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
		assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(7));
	}

	@Test
	void clearCookie_ShouldSetZeroMaxAgeAndMatchingAttributes() {
		ResponseCookie cookie = helper.clearCookie();

		assertThat(cookie.getName()).isEqualTo("refresh_token");
		assertThat(cookie.getValue()).isEmpty();
		assertThat(cookie.isHttpOnly()).isTrue();
		assertThat(cookie.isSecure()).isTrue();
		assertThat(cookie.getSameSite()).isEqualTo("Lax");
		assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
		assertThat(cookie.getMaxAge()).isZero();
	}

	@Test
	void extractRawToken_WhenCookiePresent_ShouldReturnValue() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setCookies(
				new Cookie("other_cookie", "other"),
				new Cookie("refresh_token", "sample-value"));

		assertThat(helper.extractRawToken(request)).isEqualTo("sample-value");
	}

	@Test
	void extractRawToken_WhenCookieMissing_ShouldReturnNull() {
		MockHttpServletRequest emptyRequest = new MockHttpServletRequest();
		assertThat(helper.extractRawToken(emptyRequest)).isNull();

		MockHttpServletRequest otherCookieRequest = new MockHttpServletRequest();
		otherCookieRequest.setCookies(new Cookie("other_cookie", "other"));
		assertThat(helper.extractRawToken(otherCookieRequest)).isNull();
	}
}
