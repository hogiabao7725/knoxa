package com.knoxa.backend.features.auth.dto.model;

import com.knoxa.backend.features.auth.dto.response.UserSummaryResponse;

public record RotatedRefreshToken(
		UserSummaryResponse user,
		String refreshToken
) {
}
