package com.knoxa.backend.features.auth.service;

import com.knoxa.backend.common.exception.AppException;
import com.knoxa.backend.common.exception.ErrorCode;
import com.knoxa.backend.features.auth.config.LoginRateLimitProperties;
import com.knoxa.backend.features.auth.dto.model.AuthSessionResult;
import com.knoxa.backend.features.auth.dto.model.RotatedRefreshToken;
import com.knoxa.backend.features.auth.dto.request.LoginRequest;
import com.knoxa.backend.features.auth.dto.request.RegisterRequest;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.dto.response.UserSummaryResponse;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.UserRepository;
import com.knoxa.backend.infra.ratelimit.RateLimitPolicy;
import com.knoxa.backend.infra.ratelimit.RateLimiter;
import com.knoxa.backend.infra.security.jwt.JwtService;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private static final String EMAIL_UNIQUE_CONSTRAINT = "uq_users_email_lower";
	private static final String USERNAME_UNIQUE_CONSTRAINT = "uq_users_username_lower";

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final RateLimiter rateLimiter;
	private final LoginRateLimitProperties loginRateLimitProperties;

	@Transactional
	public AuthSessionResult register(RegisterRequest request) {
		String email = request.email();
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new AppException(ErrorCode.AUTH_EMAIL_EXISTS);
		}
		User user = User.builder()
						.email(email)
						.username(UsernameGenerator.generate(email))
						.passwordHash(passwordEncoder.encode(request.password()))
						.displayName(request.displayName())
						.build();
		try {
			return createSession(userRepository.saveAndFlush(user));
		} catch (DataIntegrityViolationException ex) {
			throw toDuplicateUserError(ex);
		}
	}

	@Transactional
	public AuthSessionResult login(LoginRequest request, String clientIp) {
		String email = request.email();
		String accountKey = email + "|" + clientIp;
		RateLimitPolicy ipPolicy = loginRateLimitProperties.toIpPolicy();
		RateLimitPolicy accountPolicy = loginRateLimitProperties.toAccountPolicy();
		if (!rateLimiter.tryAcquire(ipPolicy, clientIp)
				|| !rateLimiter.tryAcquire(accountPolicy, accountKey)) {
			throw new AppException(ErrorCode.AUTH_TOO_MANY_ATTEMPTS);
		}

		User user = userRepository
						.findByEmailIgnoreCase(email)
						.filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
						.orElseThrow(() -> new AppException(ErrorCode.AUTH_INVALID_CREDENTIALS));

		if (user.isLocked()) {
			throw new AppException(ErrorCode.AUTH_ACCOUNT_LOCKED);
		}
		rateLimiter.reset(accountPolicy, accountKey);
		return createSession(user);
	}

	@Transactional(noRollbackFor = AppException.class)
	public AuthSessionResult refresh(String rawRefreshToken) {
		RotatedRefreshToken rotated = refreshTokenService.rotate(rawRefreshToken);
		UserSummaryResponse user = rotated.user();
		String accessToken = jwtService.generateAccessToken(user.id(), user.role());
		return new AuthSessionResult(new AuthResponse(accessToken, user), rotated.refreshToken());
	}

	@Transactional
	public void logout(String rawRefreshToken) {
		refreshTokenService.revokeByRawToken(rawRefreshToken);
	}

	private RuntimeException toDuplicateUserError(DataIntegrityViolationException ex) {
		String message = String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
		if (message.contains(EMAIL_UNIQUE_CONSTRAINT)) {
			return new AppException(ErrorCode.AUTH_EMAIL_EXISTS, ex);
		}
		if (message.contains(USERNAME_UNIQUE_CONSTRAINT)) {
			return new AppException(ErrorCode.AUTH_USERNAME_EXISTS, ex);
		}
		return ex;
	}

	private AuthSessionResult createSession(User user) {
		String accessToken = jwtService.generateAccessToken(user.getId(), user.getRole());
		String refreshToken = refreshTokenService.issueForNewSession(user);
		return new AuthSessionResult(
				new AuthResponse(accessToken, UserSummaryResponse.from(user)),
				refreshToken
		);
	}
}
