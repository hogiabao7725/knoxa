package com.knoxa.backend.features.auth.controller;

import com.knoxa.backend.features.auth.dto.model.AuthSessionResult;
import com.knoxa.backend.features.auth.dto.request.LoginRequest;
import com.knoxa.backend.features.auth.dto.request.RegisterRequest;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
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
	public ResponseEntity<AuthResponse> login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest
	) {
		AuthSessionResult session = authService.login(request, httpRequest.getRemoteAddr());
		return buildAuthResponse(HttpStatus.OK, session);
	}

	@PostMapping("/refresh")
	public ResponseEntity<AuthResponse> refresh(HttpServletRequest request) {
		String rawRefreshToken = refreshCookieHelper.extractRawToken(request);
		AuthSessionResult session = authService.refresh(rawRefreshToken);
		return buildAuthResponse(HttpStatus.OK, session);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request) {
		String rawRefreshToken = refreshCookieHelper.extractRawToken(request);
		authService.logout(rawRefreshToken);
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, refreshCookieHelper.clearCookie().toString())
				.build();
	}

	private ResponseEntity<AuthResponse> buildAuthResponse(HttpStatus status, AuthSessionResult session) {
		ResponseCookie cookie = refreshCookieHelper.createCookie(session.refreshToken());
		return ResponseEntity.status(status)
				.header(HttpHeaders.SET_COOKIE, cookie.toString())
				.body(session.response());
	}
}
