package com.knoxa.backend.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
		int status,
		String code,
		String message,
		String path,
		Instant timestamp,
		List<FieldError> fieldErrors) {

	public record FieldError(String field, String message) {
	}

	public static ApiErrorResponse of(ErrorCode errorCode, String message, String path) {
		return new ApiErrorResponse(
				errorCode.getHttpStatus().value(),
				errorCode.getCode(),
				message,
				path,
				Instant.now(),
				null);
	}

	public static ApiErrorResponse of(
			ErrorCode errorCode, String message, String path, List<FieldError> fieldErrors) {
		List<FieldError> safeErrors =
				(fieldErrors == null || fieldErrors.isEmpty()) ? null : List.copyOf(fieldErrors);
		return new ApiErrorResponse(
				errorCode.getHttpStatus().value(),
				errorCode.getCode(),
				message,
				path,
				Instant.now(),
				safeErrors);
	}
}
