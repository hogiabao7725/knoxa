package com.knoxa.backend.features.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.knoxa.backend.features.auth.config.AuthProperties;
import com.knoxa.backend.features.auth.entity.RefreshToken;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.RefreshTokenRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

	private static final Duration REFRESH_EXPIRATION = Duration.ofDays(7);

	@Mock private RefreshTokenRepository refreshTokenRepository;

	private RefreshTokenService refreshTokenService;

	@BeforeEach
	void setUp() {
		AuthProperties authProperties =
				new AuthProperties(REFRESH_EXPIRATION, "refresh_token", true, "Lax");
		refreshTokenService = new RefreshTokenService(refreshTokenRepository, authProperties);
	}

	@Test
	void issueForNewSession_ShouldPersistHashedTokenAndReturnRawToken() {
		User user =
				User.builder()
						.id(UUID.randomUUID())
						.email("alice@example.com")
						.username("alice_a1b2c3")
						.passwordHash("hashed-pass")
						.displayName("Alice")
						.build();
		when(refreshTokenRepository.save(any(RefreshToken.class)))
				.thenAnswer(inv -> inv.getArgument(0));

		Instant before = Instant.now();
		String rawToken = refreshTokenService.issueForNewSession(user);
		Instant after = Instant.now();

		ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
		verify(refreshTokenRepository).save(captor.capture());
		RefreshToken saved = captor.getValue();

		assertThat(rawToken).isNotBlank();
		assertThat(saved.getUser()).isSameAs(user);
		assertThat(saved.getFamilyId()).isNotNull();
		assertThat(saved.getTokenHash())
				.hasSize(64)
				.matches("^[0-9a-f]{64}$")
				.isNotEqualTo(rawToken)
				.isEqualTo(TokenHasher.sha256Hex(rawToken));
		assertThat(saved.getRevokedAt()).isNull();
		assertThat(saved.getReplacedById()).isNull();
		assertThat(saved.getCreatedAt()).isBetween(before, after);
		assertThat(saved.getExpiresAt())
				.isBetween(before.plus(REFRESH_EXPIRATION), after.plus(REFRESH_EXPIRATION));
	}
}
