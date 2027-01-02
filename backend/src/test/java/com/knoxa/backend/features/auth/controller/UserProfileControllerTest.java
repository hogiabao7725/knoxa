package com.knoxa.backend.features.auth.controller;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.knoxa.backend.common.exception.GlobalExceptionHandler;
import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.dto.request.UpdateProfileRequest;
import com.knoxa.backend.features.auth.dto.response.UserProfileResponse;
import com.knoxa.backend.features.auth.service.UserProfileService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class UserProfileControllerTest {

	@Mock private UserProfileService userProfileService;

	private MockMvc mockMvc;
	private UUID userId;

	@BeforeEach
	void setUp() {
		userId = UUID.randomUUID();
		Jwt jwt =
				Jwt.withTokenValue("test-jwt-value")
						.header("alg", "HS256")
						.subject(userId.toString())
						.issuedAt(Instant.now())
						.expiresAt(Instant.now().plusSeconds(900))
						.build();
		SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

		mockMvc =
				MockMvcBuilders.standaloneSetup(new UserProfileController(userProfileService))
						.setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
						.setControllerAdvice(new GlobalExceptionHandler())
						.build();
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void getProfile_WhenAuthenticated_ShouldReturn200AndProfile() throws Exception {
		UserProfileResponse profile =
				new UserProfileResponse(
						userId, "alice@example.com", "alice_a1b2c3", "Alice", null, "Bio text", Role.USER);
		when(userProfileService.getProfile(userId)).thenReturn(profile);

		mockMvc.perform(get("/auth/me"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(userId.toString()))
				.andExpect(jsonPath("$.email").value("alice@example.com"))
				.andExpect(jsonPath("$.username").value("alice_a1b2c3"))
				.andExpect(jsonPath("$.displayName").value("Alice"))
				.andExpect(jsonPath("$.bio").value("Bio text"))
				.andExpect(jsonPath("$.role").value("USER"));
	}

	@Test
	void updateProfile_WhenRequestValid_ShouldReturn200AndUpdatedProfile() throws Exception {
		UserProfileResponse updated =
				new UserProfileResponse(
						userId, "alice@example.com", "alice_dev", "Alice Nguyen", null, "New bio", Role.USER);
		when(userProfileService.updateProfile(
						eq(userId), eq(new UpdateProfileRequest("Alice Nguyen", "alice_dev", "New bio"))))
				.thenReturn(updated);

		mockMvc.perform(
						put("/auth/me")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "displayName": "Alice Nguyen",
										  "username": "  Alice_Dev  ",
										  "bio": "  New bio  "
										}
										"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("alice_dev"))
				.andExpect(jsonPath("$.displayName").value("Alice Nguyen"))
				.andExpect(jsonPath("$.bio").value("New bio"));
	}

	@Test
	void updateProfile_WhenUsernameContainsDotAndHyphenAndBioOmitted_ShouldReturn200WithNullBio()
			throws Exception {
		UserProfileResponse updated =
				new UserProfileResponse(
						userId,
						"alice@example.com",
						"alice.smith-dev_a1b2c3",
						"Alice Smith",
						null,
						null,
						Role.USER);
		when(userProfileService.updateProfile(
						eq(userId),
						eq(new UpdateProfileRequest("Alice Smith", "alice.smith-dev_a1b2c3", null))))
				.thenReturn(updated);

		mockMvc.perform(
						put("/auth/me")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "displayName": "Alice Smith",
										  "username": "alice.smith-dev_a1b2c3"
										}
										"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("alice.smith-dev_a1b2c3"))
				.andExpect(jsonPath("$.bio").doesNotExist());
	}

	@Test
	void updateProfile_WhenRequestInvalid_ShouldReturn400WithFieldErrors() throws Exception {
		mockMvc.perform(
						put("/auth/me")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "displayName": "   ",
										  "username": "a!"
										}
										"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItems("displayName", "username")));
	}
}
