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
	RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found");

	private final HttpStatus httpStatus;
	private final String defaultMessage;
}
