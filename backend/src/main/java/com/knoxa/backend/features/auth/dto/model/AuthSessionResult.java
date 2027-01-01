package com.knoxa.backend.features.auth.dto.model;

import com.knoxa.backend.features.auth.dto.response.AuthResponse;

public record AuthSessionResult(
		AuthResponse response,
		String refreshToken
) {
}
