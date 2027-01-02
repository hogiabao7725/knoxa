package com.knoxa.backend.features.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.knoxa.backend.common.exception.AppException;
import com.knoxa.backend.common.exception.ErrorCode;
import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.config.AuthProperties;
import com.knoxa.backend.features.auth.dto.model.RotatedRefreshToken;
import com.knoxa.backend.features.auth.entity.RefreshToken;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.RefreshTokenRepository;
import com.knoxa.backend.features.auth.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

	private static final Duration REFRESH_EXPIRATION = Duration.ofDays(7);

	@Mock private RefreshTokenRepository refreshTokenRepository;
	@Mock private UserRepository userRepository;

	private RefreshTokenService refreshTokenService;

	@BeforeEach
	void setUp() {
		AuthProperties authProperties =
				new AuthProperties(REFRESH_EXPIRATION, "refresh_token", true, "Lax");
		refreshTokenService =
				new RefreshTokenService(refreshTokenRepository, userRepository, authProperties);
	}

	@Test
	void issueForNewSession_ShouldPersistHashedTokenAndReturnRawToken() {
		User user = buildActiveUser();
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

	@Test
	void rotate_WhenValidToken_ShouldLockUserBeforeLoadingTokenAndRotateInSameFamily() {
		User user = buildActiveUser();
		UUID familyId = UUID.randomUUID();
		UUID nextId = UUID.randomUUID();
		String rawToken = "valid-sample-value";
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		Instant now = Instant.now();
		RefreshToken existing =
				RefreshToken.builder()
						.id(UUID.randomUUID())
						.user(user)
						.tokenHash(tokenHash)
						.familyId(familyId)
						.createdAt(now.minus(Duration.ofHours(1)))
						.expiresAt(now.plus(Duration.ofDays(6)))
						.build();

		stubLockAndFind(tokenHash, user, existing);
		when(refreshTokenRepository.saveAndFlush(any(RefreshToken.class)))
				.thenAnswer(
						inv -> {
							RefreshToken input = inv.getArgument(0);
							return RefreshToken.builder()
									.id(nextId)
									.user(input.getUser())
									.tokenHash(input.getTokenHash())
									.familyId(input.getFamilyId())
									.expiresAt(input.getExpiresAt())
									.createdAt(input.getCreatedAt())
									.build();
						});

		RotatedRefreshToken rotated = refreshTokenService.rotate(rawToken);

		InOrder order = inOrder(refreshTokenRepository, userRepository);
		order.verify(refreshTokenRepository).findUserIdByTokenHash(tokenHash);
		order.verify(userRepository).findByIdForUpdate(user.getId());
		order.verify(refreshTokenRepository).findByTokenHashWithUser(tokenHash);

		ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
		verify(refreshTokenRepository).saveAndFlush(captor.capture());
		RefreshToken savedNext = captor.getValue();

		assertThat(rotated.refreshToken()).isNotBlank().isNotEqualTo(rawToken);
		assertThat(rotated.user().id()).isEqualTo(user.getId());
		assertThat(rotated.user().role()).isEqualTo(Role.USER);
		assertThat(savedNext.getFamilyId()).isEqualTo(familyId);
		assertThat(savedNext.getTokenHash()).isEqualTo(TokenHasher.sha256Hex(rotated.refreshToken()));
		assertThat(existing.isRevoked()).isTrue();
		assertThat(existing.getReplacedById()).isEqualTo(nextId);
	}

	@Test
	void rotate_WhenTokenMissingOrBlank_ShouldThrowInvalidRefreshToken() {
		assertThatThrownBy(() -> refreshTokenService.rotate(null))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);

		assertThatThrownBy(() -> refreshTokenService.rotate("   "))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);

		verifyNoInteractions(refreshTokenRepository, userRepository);
	}

	@Test
	void rotate_WhenTokenNotFound_ShouldThrowInvalidRefreshToken() {
		String rawToken = "unknown-sample-value";
		when(refreshTokenRepository.findUserIdByTokenHash(TokenHasher.sha256Hex(rawToken)))
				.thenReturn(Optional.empty());

		assertThatThrownBy(() -> refreshTokenService.rotate(rawToken))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);

		verifyNoInteractions(userRepository);
		verify(refreshTokenRepository, never()).findByTokenHashWithUser(any());
		verify(refreshTokenRepository, never()).saveAndFlush(any());
		verify(refreshTokenRepository, never()).revokeFamily(any(), any());
	}

	@Test
	void rotate_WhenTokenAlreadyRevoked_ShouldRevokeFamilyAndThrowReused() {
		User user = buildActiveUser();
		UUID familyId = UUID.randomUUID();
		String rawToken = "reused-sample-value";
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		Instant now = Instant.now();
		RefreshToken revoked =
				RefreshToken.builder()
						.id(UUID.randomUUID())
						.user(user)
						.tokenHash(tokenHash)
						.familyId(familyId)
						.createdAt(now.minus(Duration.ofHours(2)))
						.expiresAt(now.plus(Duration.ofDays(5)))
						.revokedAt(now.minus(Duration.ofHours(1)))
						.build();

		stubLockAndFind(tokenHash, user, revoked);

		assertThatThrownBy(() -> refreshTokenService.rotate(rawToken))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_REFRESH_TOKEN_REUSED);

		verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
		verify(refreshTokenRepository, never()).saveAndFlush(any());
	}

	@Test
	void rotate_WhenTokenExpired_ShouldThrowInvalidRefreshToken() {
		User user = buildActiveUser();
		String rawToken = "expired-sample-value";
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		Instant now = Instant.now();
		RefreshToken expired =
				RefreshToken.builder()
						.id(UUID.randomUUID())
						.user(user)
						.tokenHash(tokenHash)
						.familyId(UUID.randomUUID())
						.createdAt(now.minus(Duration.ofDays(8)))
						.expiresAt(now.minus(Duration.ofSeconds(1)))
						.build();

		stubLockAndFind(tokenHash, user, expired);

		assertThatThrownBy(() -> refreshTokenService.rotate(rawToken))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);

		verify(refreshTokenRepository, never()).revokeFamily(any(), any());
		verify(refreshTokenRepository, never()).saveAndFlush(any());
	}

	@Test
	void rotate_WhenUserLocked_ShouldRevokeFamilyAndThrowAccountLocked() {
		User user = buildActiveUser();
		user.lock();
		UUID familyId = UUID.randomUUID();
		String rawToken = "locked-sample-value";
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		Instant now = Instant.now();
		RefreshToken existing =
				RefreshToken.builder()
						.id(UUID.randomUUID())
						.user(user)
						.tokenHash(tokenHash)
						.familyId(familyId)
						.createdAt(now.minus(Duration.ofHours(1)))
						.expiresAt(now.plus(Duration.ofDays(6)))
						.build();

		stubLockAndFind(tokenHash, user, existing);

		assertThatThrownBy(() -> refreshTokenService.rotate(rawToken))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_ACCOUNT_LOCKED);

		verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
		verify(refreshTokenRepository, never()).saveAndFlush(any());
	}

	@Test
	void revokeByRawToken_WhenTokenFound_ShouldLockUserAndRevokeFamily() {
		User user = buildActiveUser();
		String rawToken = "active-sample-value";
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		UUID familyId = UUID.randomUUID();
		Instant now = Instant.now();
		RefreshToken active =
				RefreshToken.builder()
						.id(UUID.randomUUID())
						.user(user)
						.tokenHash(tokenHash)
						.familyId(familyId)
						.createdAt(now.minus(Duration.ofMinutes(10)))
						.expiresAt(now.plus(Duration.ofDays(6)))
						.build();

		stubLockAndFind(tokenHash, user, active);

		refreshTokenService.revokeByRawToken(rawToken);

		InOrder order = inOrder(refreshTokenRepository, userRepository);
		order.verify(refreshTokenRepository).findUserIdByTokenHash(tokenHash);
		order.verify(userRepository).findByIdForUpdate(user.getId());
		order.verify(refreshTokenRepository).findByTokenHashWithUser(tokenHash);
		order.verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
	}

	@Test
	void revokeByRawToken_WhenTokenAlreadyRevoked_ShouldStillRevokeFamily() {
		User user = buildActiveUser();
		String rawToken = "already-revoked-sample";
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		UUID familyId = UUID.randomUUID();
		Instant originalRevokedAt = Instant.now().minus(Duration.ofHours(1));
		RefreshToken revoked =
				RefreshToken.builder()
						.id(UUID.randomUUID())
						.user(user)
						.tokenHash(tokenHash)
						.familyId(familyId)
						.createdAt(originalRevokedAt.minus(Duration.ofHours(1)))
						.expiresAt(Instant.now().plus(Duration.ofDays(6)))
						.revokedAt(originalRevokedAt)
						.build();

		stubLockAndFind(tokenHash, user, revoked);

		refreshTokenService.revokeByRawToken(rawToken);

		verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
	}

	@Test
	void revokeByRawToken_WhenMissingOrBlank_ShouldDoNothing() {
		refreshTokenService.revokeByRawToken(null);
		refreshTokenService.revokeByRawToken(" ");

		verifyNoInteractions(refreshTokenRepository, userRepository);
	}

	private void stubLockAndFind(String tokenHash, User user, RefreshToken token) {
		when(refreshTokenRepository.findUserIdByTokenHash(tokenHash))
				.thenReturn(Optional.of(user.getId()));
		when(userRepository.findByIdForUpdate(user.getId())).thenReturn(Optional.of(user));
		when(refreshTokenRepository.findByTokenHashWithUser(tokenHash))
				.thenReturn(Optional.of(token));
	}

	private User buildActiveUser() {
		return User.builder()
				.id(UUID.randomUUID())
				.email("alice@example.com")
				.username("alice_a1b2c3")
				.passwordHash("hashed-pass")
				.displayName("Alice")
				.build();
	}
}
