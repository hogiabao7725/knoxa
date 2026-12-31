package com.knoxa.backend.features.auth.dto.response;

import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.entity.User;
import java.util.UUID;

public record UserSummaryResponse(
		UUID id,
		String email,
		String username,
		String displayName,
		String avatarUrl,
		Role role
) {
	public static UserSummaryResponse from(User user) {
		return new UserSummaryResponse(
				user.getId(),
				user.getEmail(),
				user.getUsername(),
				user.getDisplayName(),
				user.getAvatarUrl(),
				user.getRole());
	}
}
