package com.knoxa.backend.features.auth.controller;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.knoxa.backend.common.exception.GlobalExceptionHandler;
import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.dto.response.UserSummaryResponse;
import com.knoxa.backend.features.auth.service.AuthService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

	@Mock private AuthService authService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc =
				MockMvcBuilders.standaloneSetup(new AuthController(authService))
						.setControllerAdvice(new GlobalExceptionHandler())
						.build();
	}

	@Test
	void register_WhenRequestValid_ShouldReturn201AndAuthResponse() throws Exception {
		UUID userId = UUID.randomUUID();
		AuthResponse response =
				new AuthResponse(
						"jwt-token",
						new UserSummaryResponse(
								userId, "alice@example.com", "alice_a1b2c3", "Alice", null, Role.USER));
		when(authService.register(any())).thenReturn(response);

		mockMvc.perform(
						post("/auth/register")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "email": "alice@example.com",
										  "password": "password123",
										  "displayName": "Alice"
										}
										"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accessToken").value("jwt-token"))
				.andExpect(jsonPath("$.user.id").value(userId.toString()))
				.andExpect(jsonPath("$.user.email").value("alice@example.com"))
				.andExpect(jsonPath("$.user.username").value("alice_a1b2c3"))
				.andExpect(jsonPath("$.user.displayName").value("Alice"))
				.andExpect(jsonPath("$.user.role").value("USER"));
	}

	@Test
	void register_WhenRequestInvalid_ShouldReturn400WithFieldErrors() throws Exception {
		mockMvc.perform(
						post("/auth/register")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "email": "not-an-email",
										  "password": "short",
										  "displayName": ""
										}
										"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors").isArray())
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItems("email", "password", "displayName")));
	}

	@Test
	void register_WhenPasswordExceeds72Utf8Bytes_ShouldReturn400WithFieldError() throws Exception {
		String nonAsciiPassword = "é".repeat(37); // 37 chars = 74 UTF-8 bytes

		mockMvc.perform(
						post("/auth/register")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "email": "alice@example.com",
										  "password": "%s",
										  "displayName": "Alice"
										}
										"""
												.formatted(nonAsciiPassword)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("password"))
				.andExpect(jsonPath("$.fieldErrors[0].message").value("Password must not exceed 72 bytes"));
	}

	@Test
	void login_WhenRequestValid_ShouldReturn200AndAuthResponse() throws Exception {
		UUID userId = UUID.randomUUID();
		AuthResponse response =
				new AuthResponse(
						"jwt-token",
						new UserSummaryResponse(
								userId, "alice@example.com", "alice_a1b2c3", "Alice", null, Role.USER));
		when(authService.login(any())).thenReturn(response);

		mockMvc.perform(
						post("/auth/login")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "email": "alice@example.com",
										  "password": "password123"
										}
										"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").value("jwt-token"))
				.andExpect(jsonPath("$.user.id").value(userId.toString()))
				.andExpect(jsonPath("$.user.role").value("USER"));
	}

	@Test
	void login_WhenRequestInvalid_ShouldReturn400WithFieldErrors() throws Exception {
		mockMvc.perform(
						post("/auth/login")
								.contentType(MediaType.APPLICATION_JSON)
								.content(
										"""
										{
										  "email": "invalid",
										  "password": ""
										}
										"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[*].field", hasItems("email", "password")));
	}
}
