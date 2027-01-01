package com.knoxa.backend.features.auth.controller;

import com.knoxa.backend.features.auth.dto.request.LoginRequest;
import com.knoxa.backend.features.auth.dto.request.RegisterRequest;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.service.AuthService;
import com.knoxa.backend.features.auth.dto.model.AuthSessionResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final RefreshCookieHelper refreshCookieHelper;

	@PostMapping("/register")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		AuthSessionResult session = authService.register(request);
		return buildAuthResponse(HttpStatus.CREATED, session);
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		AuthSessionResult session = authService.login(request);
		return buildAuthResponse(HttpStatus.OK, session);
	}

	private ResponseEntity<AuthResponse> buildAuthResponse(HttpStatus status, AuthSessionResult session) {
		ResponseCookie cookie = refreshCookieHelper.createCookie(session.refreshToken());
		return ResponseEntity.status(status)
				.header(HttpHeaders.SET_COOKIE, cookie.toString())
				.body(session.response());
	}
}
