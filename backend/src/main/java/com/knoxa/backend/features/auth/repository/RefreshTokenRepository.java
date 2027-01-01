package com.knoxa.backend.features.auth.repository;

import com.knoxa.backend.features.auth.entity.RefreshToken;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

}
