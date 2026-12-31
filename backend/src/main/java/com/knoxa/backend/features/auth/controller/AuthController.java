package com.knoxa.backend.features.auth.controller;

import com.knoxa.backend.features.auth.dto.request.LoginRequest;
import com.knoxa.backend.features.auth.dto.request.RegisterRequest;
import com.knoxa.backend.features.auth.dto.response.AuthResponse;
import com.knoxa.backend.features.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
		return authService.register(request);
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}
}
