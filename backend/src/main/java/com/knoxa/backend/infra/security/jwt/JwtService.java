package com.knoxa.backend.infra.security.jwt;

import com.knoxa.backend.common.security.Role;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtService {

	private final JwtEncoder jwtEncoder;
	private final JwtProperties jwtProperties;

	public String generateAccessToken(UUID userId, Role role) {
		Instant now = Instant.now();
		Instant expiresAt = now.plus(jwtProperties.accessExpiration());

		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		JwtClaimsSet claims =
				JwtClaimsSet.builder()
						.subject(userId.toString())
						.issuedAt(now)
						.expiresAt(expiresAt)
						.claim(JwtConfig.ROLE_CLAIM, role.name())
						.build();

		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}
}
