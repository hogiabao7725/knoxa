package com.knoxa.backend.features.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.knoxa.backend.common.exception.AppException;
import com.knoxa.backend.common.exception.ErrorCode;
import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.config.LoginRateLimitProperties;
import com.knoxa.backend.features.auth.dto.model.AuthSessionResult;
import com.knoxa.backend.features.auth.dto.model.RotatedRefreshToken;
import com.knoxa.backend.features.auth.dto.request.LoginRequest;
import com.knoxa.backend.features.auth.dto.request.RegisterRequest;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.dto.response.UserSummaryResponse;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.entity.UserStatus;
import com.knoxa.backend.features.auth.repository.UserRepository;
import com.knoxa.backend.infra.ratelimit.RateLimitPolicy;
import com.knoxa.backend.infra.ratelimit.RateLimiter;
import com.knoxa.backend.infra.security.jwt.JwtService;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock private UserRepository userRepository;
	@Mock private PasswordEncoder passwordEncoder;
	@Mock private JwtService jwtService;
	@Mock private RefreshTokenService refreshTokenService;
	@Mock private RateLimiter rateLimiter;

	private static final String CLIENT_IP = "203.0.113.10";

	private RateLimitPolicy accountPolicy;
	private RateLimitPolicy ipPolicy;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		LoginRateLimitProperties properties =
				new LoginRateLimitProperties(5, 30, Duration.ofMinutes(15));
		accountPolicy = properties.toAccountPolicy();
		ipPolicy = properties.toIpPolicy();
		authService =
				new AuthService(
						userRepository,
						passwordEncoder,
						jwtService,
						refreshTokenService,
						rateLimiter,
						properties);
	}

	@Test
	void register_WhenInputValid_ShouldNormalizeGenerateUsernameAndReturnAuthSession() {
		UUID savedId = UUID.randomUUID();
		RegisterRequest request =
				new RegisterRequest("  Alice@Example.com  ", "password123", "  Alice Nguyen  ");

		when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("hashed-pass");
		stubSaveAssigningId(savedId);
		when(jwtService.generateAccessToken(savedId, Role.USER)).thenReturn("jwt-token");
		when(refreshTokenService.issueForNewSession(any(User.class))).thenReturn("raw-refresh-value");

		AuthSessionResult session = authService.register(request);
		AuthResponse response = session.response();

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).saveAndFlush(userCaptor.capture());
		User unsaved = userCaptor.getValue();

		assertThat(unsaved.getId()).isNull();
		assertThat(unsaved.getEmail()).isEqualTo("alice@example.com");
		assertThat(unsaved.getUsername()).matches("^alice_[a-z0-9]{6}$");
		assertThat(unsaved.getPasswordHash()).isEqualTo("hashed-pass");
		assertThat(unsaved.getDisplayName()).isEqualTo("Alice Nguyen");
		assertThat(unsaved.getRole()).isEqualTo(Role.USER);
		assertThat(unsaved.getStatus()).isEqualTo(UserStatus.ACTIVE);

		verify(jwtService).generateAccessToken(savedId, Role.USER);
		verify(refreshTokenService).issueForNewSession(any(User.class));
		assertThat(session.refreshToken()).isEqualTo("raw-refresh-value");
		assertThat(response.accessToken()).isEqualTo("jwt-token");
		assertThat(response.user().id()).isEqualTo(savedId);
		assertThat(response.user().email()).isEqualTo("alice@example.com");
		assertThat(response.user().username()).isEqualTo(unsaved.getUsername());
		assertThat(response.user().displayName()).isEqualTo("Alice Nguyen");
		assertThat(response.user().role()).isEqualTo(Role.USER);
	}

	@Test
	void register_WhenEmailPrefixTooShort_ShouldFallbackToDefaultUsernamePrefix() {
		UUID savedId = UUID.randomUUID();
		RegisterRequest request = new RegisterRequest("a+@example.com", "password123", "Alice");

		when(userRepository.existsByEmailIgnoreCase("a+@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("hashed-pass");
		stubSaveAssigningId(savedId);
		when(jwtService.generateAccessToken(savedId, Role.USER)).thenReturn("jwt-token");
		when(refreshTokenService.issueForNewSession(any(User.class))).thenReturn("raw-refresh-value");

		AuthSessionResult session = authService.register(request);

		assertThat(session.response().user().username()).matches("^user_[a-z0-9]{6}$");
	}

	@Test
	void register_WhenEmailAlreadyExists_ShouldThrowAuthEmailExists() {
		RegisterRequest request = new RegisterRequest("alice@example.com", "password123", "Alice");
		when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

		assertThatThrownBy(() -> authService.register(request))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_EMAIL_EXISTS);

		verify(passwordEncoder, never()).encode(any());
		verify(userRepository, never()).saveAndFlush(any());
		verify(jwtService, never()).generateAccessToken(any(), any());
		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void register_WhenConcurrentEmailConflict_ShouldMapToAuthEmailExists() {
		RegisterRequest request = new RegisterRequest("alice@example.com", "password123", "Alice");
		SQLException psqlException =
				new SQLException("duplicate key value violates unique constraint \"uq_users_email_lower\"");
		DataIntegrityViolationException springException =
				new DataIntegrityViolationException("constraint violation", psqlException);

		when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("hashed-pass");
		when(userRepository.saveAndFlush(any(User.class))).thenThrow(springException);

		assertThatThrownBy(() -> authService.register(request))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_EMAIL_EXISTS);

		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void register_WhenUnknownDataIntegrityViolation_ShouldRethrowOriginalException() {
		RegisterRequest request = new RegisterRequest("alice@example.com", "password123", "Alice");
		DataIntegrityViolationException unknownException =
				new DataIntegrityViolationException("some other constraint error");

		when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("hashed-pass");
		when(userRepository.saveAndFlush(any(User.class))).thenThrow(unknownException);

		assertThatThrownBy(() -> authService.register(request)).isSameAs(unknownException);
		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void login_WhenCredentialsValidAndActive_ShouldReturnAuthSessionAndResetOnlyAccountLimit() {
		User user = buildActiveUser();
		LoginRequest request = new LoginRequest("  ALICE@Example.com  ", "password123");
		String accountKey = "alice@example.com|" + CLIENT_IP;

		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(true);
		when(rateLimiter.tryAcquire(accountPolicy, accountKey)).thenReturn(true);
		when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("password123", "hashed-pass")).thenReturn(true);
		when(jwtService.generateAccessToken(user.getId(), Role.USER)).thenReturn("jwt-token");
		when(refreshTokenService.issueForNewSession(user)).thenReturn("raw-refresh-value");

		AuthSessionResult session = authService.login(request, CLIENT_IP);
		AuthResponse response = session.response();

		verify(rateLimiter).reset(accountPolicy, accountKey);
		verify(rateLimiter, never()).reset(ipPolicy, CLIENT_IP);
		assertThat(session.refreshToken()).isEqualTo("raw-refresh-value");
		assertThat(response.accessToken()).isEqualTo("jwt-token");
		assertThat(response.user().id()).isEqualTo(user.getId());
		assertThat(response.user().email()).isEqualTo("alice@example.com");
		assertThat(response.user().username()).isEqualTo("alice_a1b2c3");
		assertThat(response.user().role()).isEqualTo(Role.USER);
	}

	@Test
	void login_WhenIpRateLimited_ShouldThrowTooManyAttemptsWithoutCheckingAccountOrDb() {
		LoginRequest request = new LoginRequest("alice@example.com", "password123");
		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(false);

		assertThatThrownBy(() -> authService.login(request, CLIENT_IP))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_TOO_MANY_ATTEMPTS);

		verify(rateLimiter, never()).tryAcquire(accountPolicy, "alice@example.com|" + CLIENT_IP);
		verifyNoInteractions(userRepository, passwordEncoder, jwtService, refreshTokenService);
		verify(rateLimiter, never()).reset(any(), any());
	}

	@Test
	void login_WhenAccountIpRateLimited_ShouldThrowTooManyAttemptsWithoutTouchingDbOrPasswordEncoder() {
		LoginRequest request = new LoginRequest("alice@example.com", "password123");
		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(true);
		when(rateLimiter.tryAcquire(accountPolicy, "alice@example.com|" + CLIENT_IP)).thenReturn(false);

		assertThatThrownBy(() -> authService.login(request, CLIENT_IP))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_TOO_MANY_ATTEMPTS);

		verifyNoInteractions(userRepository, passwordEncoder, jwtService, refreshTokenService);
		verify(rateLimiter, never()).reset(any(), any());
	}

	@Test
	void login_WhenEmailNotFound_ShouldThrowInvalidCredentialsWithoutResetting() {
		LoginRequest request = new LoginRequest("missing@example.com", "password123");
		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(true);
		when(rateLimiter.tryAcquire(accountPolicy, "missing@example.com|" + CLIENT_IP)).thenReturn(true);
		when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.login(request, CLIENT_IP))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_CREDENTIALS);

		verify(rateLimiter, never()).reset(any(), any());
		verify(jwtService, never()).generateAccessToken(any(), any());
		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void login_WhenPasswordIncorrect_ShouldThrowInvalidCredentialsWithoutResetting() {
		User user = buildActiveUser();
		LoginRequest request = new LoginRequest("alice@example.com", "wrong-pass");

		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(true);
		when(rateLimiter.tryAcquire(accountPolicy, "alice@example.com|" + CLIENT_IP)).thenReturn(true);
		when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong-pass", "hashed-pass")).thenReturn(false);

		assertThatThrownBy(() -> authService.login(request, CLIENT_IP))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_CREDENTIALS);

		verify(rateLimiter, never()).reset(any(), any());
		verify(jwtService, never()).generateAccessToken(any(), any());
		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void login_WhenAccountLockedAndPasswordValid_ShouldThrowAccountLockedWithoutResetting() {
		User user = buildActiveUser();
		user.lock();
		LoginRequest request = new LoginRequest("alice@example.com", "password123");

		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(true);
		when(rateLimiter.tryAcquire(accountPolicy, "alice@example.com|" + CLIENT_IP)).thenReturn(true);
		when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("password123", "hashed-pass")).thenReturn(true);

		assertThatThrownBy(() -> authService.login(request, CLIENT_IP))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_ACCOUNT_LOCKED);

		verify(rateLimiter, never()).reset(any(), any());
		verify(jwtService, never()).generateAccessToken(any(), any());
		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void login_WhenAccountLockedAndPasswordInvalid_ShouldThrowInvalidCredentialsWithoutResetting() {
		User user = buildActiveUser();
		user.lock();
		LoginRequest request = new LoginRequest("alice@example.com", "wrong-pass");

		when(rateLimiter.tryAcquire(ipPolicy, CLIENT_IP)).thenReturn(true);
		when(rateLimiter.tryAcquire(accountPolicy, "alice@example.com|" + CLIENT_IP)).thenReturn(true);
		when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong-pass", "hashed-pass")).thenReturn(false);

		assertThatThrownBy(() -> authService.login(request, CLIENT_IP))
				.isInstanceOf(AppException.class)
				.extracting("errorCode")
				.isEqualTo(ErrorCode.AUTH_INVALID_CREDENTIALS);

		verify(rateLimiter, never()).reset(any(), any());
		verify(refreshTokenService, never()).issueForNewSession(any());
	}

	@Test
	void refresh_WhenTokenValid_ShouldIssueNewAccessTokenAndReturnSession() {
		UUID userId = UUID.randomUUID();
		UserSummaryResponse userSummary =
				new UserSummaryResponse(
						userId, "alice@example.com", "alice_a1b2c3", "Alice", null, Role.USER);
		when(refreshTokenService.rotate("old-sample-value"))
				.thenReturn(new RotatedRefreshToken(userSummary, "new-sample-value"));
		when(jwtService.generateAccessToken(userId, Role.USER)).thenReturn("new-jwt-token");

		AuthSessionResult session = authService.refresh("old-sample-value");

		assertThat(session.refreshToken()).isEqualTo("new-sample-value");
		assertThat(session.response().accessToken()).isEqualTo("new-jwt-token");
		assertThat(session.response().user()).isEqualTo(userSummary);
	}

	@Test
	void logout_ShouldDelegateRevokeByRawToken() {
		authService.logout("sample-value");

		verify(refreshTokenService).revokeByRawToken("sample-value");
	}

	private void stubSaveAssigningId(UUID id) {
		when(userRepository.saveAndFlush(any(User.class)))
				.thenAnswer(
						inv -> {
							User input = inv.getArgument(0);
							return User.builder()
									.id(id)
									.email(input.getEmail())
									.username(input.getUsername())
									.passwordHash(input.getPasswordHash())
									.displayName(input.getDisplayName())
									.role(input.getRole())
									.status(input.getStatus())
									.build();
						});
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
