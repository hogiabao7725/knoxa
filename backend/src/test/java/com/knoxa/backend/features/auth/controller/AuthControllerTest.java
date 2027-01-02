package com.knoxa.backend.features.auth.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.knoxa.backend.common.exception.GlobalExceptionHandler;
import com.knoxa.backend.common.security.Role;
import com.knoxa.backend.features.auth.config.AuthProperties;
import com.knoxa.backend.features.auth.dto.model.AuthSessionResult;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.dto.response.UserSummaryResponse;
import com.knoxa.backend.features.auth.service.AuthService;
import jakarta.servlet.http.Cookie;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuthProperties authProperties =
                new AuthProperties(Duration.ofDays(7), "refresh_token", true, "Lax");
        RefreshCookieHelper refreshCookieHelper = new RefreshCookieHelper(authProperties, "/api/v1");
        mockMvc =
                MockMvcBuilders.standaloneSetup(new AuthController(authService, refreshCookieHelper))
                        .setControllerAdvice(new GlobalExceptionHandler())
                        .build();
    }

    @Test
    void register_WhenRequestValid_ShouldReturn201AuthResponseAndSetCookie() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response =
                new AuthResponse(
                        "jwt-token",
                        new UserSummaryResponse(
                                userId, "alice@example.com", "alice_a1b2c3", "Alice", null, Role.USER));
        when(authService.register(any())).thenReturn(new AuthSessionResult(response, "sample-cookie-value"));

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
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=sample-cookie-value")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Lax")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/auth")))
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
    void login_WhenRequestValid_ShouldReturn200AuthResponseAndSetCookie() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response =
                new AuthResponse(
                        "jwt-token",
                        new UserSummaryResponse(
                                userId, "alice@example.com", "alice_a1b2c3", "Alice", null, Role.USER));
        when(authService.login(any(), any())).thenReturn(new AuthSessionResult(response, "sample-cookie-value"));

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
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=sample-cookie-value")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Lax")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/auth")))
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

    @Test
    void refresh_WhenCookieValid_ShouldReturn200AuthResponseAndRotateCookie() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response =
                new AuthResponse(
                        "new-jwt-token",
                        new UserSummaryResponse(
                                userId, "alice@example.com", "alice_a1b2c3", "Alice", null, Role.USER));
        when(authService.refresh("old-sample-value"))
                .thenReturn(new AuthSessionResult(response, "new-sample-value"));

        mockMvc.perform(
                        post("/auth/refresh")
                                .cookie(new Cookie("refresh_token", "old-sample-value")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=new-sample-value")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Lax")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/auth")))
                .andExpect(jsonPath("$.accessToken").value("new-jwt-token"))
                .andExpect(jsonPath("$.user.id").value(userId.toString()));
    }

    @Test
    void logout_WhenCookiePresent_ShouldReturn204AndClearCookie() throws Exception {
        mockMvc.perform(
                        post("/auth/logout")
                                .cookie(new Cookie("refresh_token", "sample-value")))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/auth")));

        verify(authService).logout("sample-value");
    }

    @Test
    void logout_WhenCookieMissing_ShouldReturn204AndClearCookie() throws Exception {
        mockMvc.perform(post("/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

        verify(authService).logout(null);
    }
}
