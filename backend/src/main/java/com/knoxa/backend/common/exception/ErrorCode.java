package com.knoxa.backend.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	// === System ===
	INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred"),
	INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Invalid request"),
	VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Request validation failed"),
	RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found"),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed"),
	UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type"),

	// === Security ===
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Authentication required"),
	FORBIDDEN(HttpStatus.FORBIDDEN, "Access denied"),

	// === Auth ===
	AUTH_EMAIL_EXISTS(HttpStatus.CONFLICT, "Email is already registered"),
	AUTH_USERNAME_EXISTS(HttpStatus.CONFLICT, "Username is already taken"),
	AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid email or password"),
	AUTH_ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Account is locked"),
	AUTH_INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token"),
	AUTH_REFRESH_TOKEN_REUSED(HttpStatus.UNAUTHORIZED, "Refresh token has been revoked"),
	AUTH_TOO_MANY_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Too many failed login attempts");

	private final HttpStatus httpStatus;
	private final String defaultMessage;
}
