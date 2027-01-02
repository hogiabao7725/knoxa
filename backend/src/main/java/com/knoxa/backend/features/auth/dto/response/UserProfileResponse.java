package com.knoxa.backend.features.auth.dto.response;

import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.entity.User;
import java.util.UUID;

public record UserProfileResponse(
		UUID id,
		String email,
		String username,
		String displayName,
		String avatarUrl,
		String bio,
		Role role
) {
	public static UserProfileResponse from(User user) {
		return new UserProfileResponse(
				user.getId(),
				user.getEmail(),
				user.getUsername(),
				user.getDisplayName(),
				user.getAvatarUrl(),
				user.getBio(),
				user.getRole());
	}
}
