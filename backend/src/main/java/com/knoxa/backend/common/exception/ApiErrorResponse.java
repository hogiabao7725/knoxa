package com.knoxa.backend.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.util.CollectionUtils;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
		String code,
		String message,
		List<FieldError> fieldErrors
) {
	public record FieldError(String field, String message) {
	}

	public static ApiErrorResponse of(ErrorCode errorCode, String message) {
		return new ApiErrorResponse(errorCode.name(), message, null);
	}

	public static ApiErrorResponse of(
			ErrorCode errorCode,
			String message,
			List<FieldError> fieldErrors
	) {
		List<FieldError> safeErrors =
				CollectionUtils.isEmpty(fieldErrors) ? null : List.copyOf(fieldErrors);
		return new ApiErrorResponse(errorCode.name(), message, safeErrors);
	}
}
