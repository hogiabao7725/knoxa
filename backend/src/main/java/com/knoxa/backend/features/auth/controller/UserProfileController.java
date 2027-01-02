package com.knoxa.backend.features.auth.controller;

import com.knoxa.backend.features.auth.dto.request.UpdateProfileRequest;
import com.knoxa.backend.features.auth.dto.response.UserProfileResponse;
import com.knoxa.backend.features.auth.service.UserProfileService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth/me")
@RequiredArgsConstructor
public class UserProfileController {

	private final UserProfileService userProfileService;

	@GetMapping
	public UserProfileResponse getProfile(@AuthenticationPrincipal Jwt jwt) {
		return userProfileService.getProfile(UUID.fromString(jwt.getSubject()));
	}

	@PatchMapping
	public UserProfileResponse updateProfile(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateProfileRequest request) {
		return userProfileService.updateProfile(UUID.fromString(jwt.getSubject()), request);
	}
}
