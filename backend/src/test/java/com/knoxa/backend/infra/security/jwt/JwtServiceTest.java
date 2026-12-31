package com.knoxa.backend.infra.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.knoxa.backend.common.security.Role;
import java.time.Duration;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

class JwtServiceTest {

	private static final String VALID_SECRET = "knoxa-test-secret-key-at-least-32-bytes-long";

	private final JwtConfig jwtConfig = new JwtConfig();

	@Test
	void generateAccessToken_WhenValidClaims_ShouldCreateDecodableJwtWithExpectedClaims() {
		JwtProperties props = new JwtProperties(VALID_SECRET, Duration.ofMinutes(15));
		SecretKey key = jwtConfig.jwtSecretKey(props);
		JwtEncoder encoder = jwtConfig.jwtEncoder(key);
		JwtDecoder decoder = jwtConfig.jwtDecoder(key);
		JwtService jwtService = new JwtService(encoder, props);

		UUID userId = UUID.randomUUID();
		String token = jwtService.generateAccessToken(userId, Role.USER);

		Jwt decoded = decoder.decode(token);
		assertThat(decoded.getSubject()).isEqualTo(userId.toString());
		assertThat(decoded.getClaimAsString(JwtConfig.ROLE_CLAIM)).isEqualTo(Role.USER.name());
		assertThat(decoded.getClaims()).doesNotContainKeys("email", "username");
		assertThat(decoded.getExpiresAt()).isAfter(decoded.getIssuedAt());
	}

	@Test
	void jwtSecretKey_WhenSecretTooShort_ShouldThrowIllegalArgumentException() {
		JwtProperties props = new JwtProperties("short-secret", Duration.ofMinutes(15));

		assertThatThrownBy(() -> jwtConfig.jwtSecretKey(props))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("32");
	}

	@Test
	void jwtAuthenticationConverter_WhenRoleClaimPresent_ShouldMapToRoleAuthority() {
		JwtProperties props = new JwtProperties(VALID_SECRET, Duration.ofMinutes(15));
		SecretKey key = jwtConfig.jwtSecretKey(props);
		JwtEncoder encoder = jwtConfig.jwtEncoder(key);
		JwtDecoder decoder = jwtConfig.jwtDecoder(key);
		JwtService jwtService = new JwtService(encoder, props);
		JwtAuthenticationConverter converter = jwtConfig.jwtAuthenticationConverter();

		String token = jwtService.generateAccessToken(UUID.randomUUID(), Role.ADMIN);
		Jwt decoded = decoder.decode(token);

		Authentication authentication = converter.convert(decoded);
		assertThat(authentication).isNotNull();
		assertThat(authentication.getAuthorities())
				.extracting("authority")
				.contains(JwtConfig.ROLE_PREFIX + Role.ADMIN.name());
	}

	@Test
	void jwtProperties_WhenAccessExpirationNotPositive_ShouldThrowIllegalArgumentException() {
		assertThatThrownBy(() -> new JwtProperties(VALID_SECRET, Duration.ZERO))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("positive");
	}
}
