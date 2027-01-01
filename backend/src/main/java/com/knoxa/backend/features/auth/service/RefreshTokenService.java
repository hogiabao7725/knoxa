package com.knoxa.backend.features.auth.service;

import com.knoxa.backend.features.auth.config.AuthProperties;
import com.knoxa.backend.features.auth.entity.RefreshToken;
import com.knoxa.backend.features.auth.entity.User;
import com.knoxa.backend.features.auth.repository.RefreshTokenRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

	private final RefreshTokenRepository refreshTokenRepository;
	private final AuthProperties authProperties;

	@Transactional
	public String issueForNewSession(User user) {
		String rawToken = TokenHasher.generateRawToken();
		Instant now = Instant.now();

		RefreshToken refreshToken = RefreshToken.builder()
				.user(user)
				.tokenHash(TokenHasher.sha256Hex(rawToken))
				.familyId(UUID.randomUUID())
				.expiresAt(now.plus(authProperties.refreshExpiration()))
				.createdAt(now)
				.build();

		refreshTokenRepository.save(refreshToken);
		return rawToken;
	}
}
