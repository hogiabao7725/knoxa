package com.knoxa.backend.features.auth.dto.response;

public record AuthResponse(
        String accessToken,
        UserSummaryResponse user
) {
}
