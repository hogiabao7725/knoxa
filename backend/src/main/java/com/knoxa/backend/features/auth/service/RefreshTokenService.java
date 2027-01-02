package com.knoxa.backend.features.auth.service;

import com.knoxa.backend.common.exception.AppException;
import com.knoxa.backend.common.exception.ErrorCode;
import com.knoxa.backend.features.auth.config.AuthProperties;
import com.knoxa.backend.features.auth.dto.model.RotatedRefreshToken;
import com.knoxa.backend.features.auth.dto.response.UserSummaryResponse;
import com.knoxa.backend.features.auth.entity.RefreshToken;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.RefreshTokenRepository;
import com.knoxa.backend.features.auth.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

	private final RefreshTokenRepository refreshTokenRepository;
	private final UserRepository userRepository;
	private final AuthProperties authProperties;

	@Transactional
	public String issueForNewSession(User user) {
		String rawToken = TokenHasher.generateRawToken();
		RefreshToken token = buildToken(user, rawToken, UUID.randomUUID(), Instant.now());
		refreshTokenRepository.save(token);
		return rawToken;
	}

	@Transactional(noRollbackFor = AppException.class)
	public RotatedRefreshToken rotate(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new AppException(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);
		}

		Instant now = Instant.now();
		RefreshToken existing = lockAndFind(rawToken)
				.orElseThrow(() -> new AppException(ErrorCode.AUTH_INVALID_REFRESH_TOKEN));

		if (existing.isRevoked()) {
			refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
			throw new AppException(ErrorCode.AUTH_REFRESH_TOKEN_REUSED);
		}
		if (existing.isExpired(now)) {
			throw new AppException(ErrorCode.AUTH_INVALID_REFRESH_TOKEN);
		}

		User user = existing.getUser();
		if (user.isLocked()) {
			refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
			throw new AppException(ErrorCode.AUTH_ACCOUNT_LOCKED);
		}

		String newRawToken = TokenHasher.generateRawToken();
		RefreshToken nextToken = buildToken(user, newRawToken, existing.getFamilyId(), now);
		RefreshToken savedNext = refreshTokenRepository.saveAndFlush(nextToken);
		existing.revoke(now, savedNext.getId());

		return new RotatedRefreshToken(UserSummaryResponse.from(user), newRawToken);
	}

	@Transactional
	public void revokeByRawToken(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			return;
		}
		lockAndFind(rawToken)
				.ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now()));
	}

	private Optional<RefreshToken> lockAndFind(String rawToken) {
		String tokenHash = TokenHasher.sha256Hex(rawToken);
		return refreshTokenRepository
				.findUserIdByTokenHash(tokenHash)
				.flatMap(userRepository::findByIdForUpdate)
				.flatMap(user -> refreshTokenRepository.findByTokenHashWithUser(tokenHash));
	}

	private RefreshToken buildToken(User user, String rawToken, UUID familyId, Instant now) {
		return RefreshToken.builder()
				.user(user)
				.tokenHash(TokenHasher.sha256Hex(rawToken))
				.familyId(familyId)
				.expiresAt(now.plus(authProperties.refreshExpiration()))
				.createdAt(now)
				.build();
	}
}
