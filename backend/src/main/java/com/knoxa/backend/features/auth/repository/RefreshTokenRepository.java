package com.knoxa.backend.features.auth.repository;

import com.knoxa.backend.features.auth.entity.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

	@Query("SELECT rt.user.id FROM RefreshToken rt WHERE rt.tokenHash = :tokenHash")
	Optional<UUID> findUserIdByTokenHash(@Param("tokenHash") String tokenHash);

	@Query("SELECT rt FROM RefreshToken rt JOIN FETCH rt.user WHERE rt.tokenHash = :tokenHash")
	Optional<RefreshToken> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			UPDATE RefreshToken rt
			SET rt.revokedAt = :revokedAt
			WHERE rt.familyId = :familyId AND rt.revokedAt IS NULL
			""")
	void revokeFamily(@Param("familyId") UUID familyId, @Param("revokedAt") Instant revokedAt);
}
