package com.knoxa.backend.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.knoxa.backend.common.logging.TraceConstants;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
		String code,
		String message,
		String traceId,
		List<FieldError> fieldErrors
) {
	public record FieldError(String field, String message) {
	}

	public static ApiErrorResponse of(ErrorCode errorCode, String message) {
		return new ApiErrorResponse(errorCode.name(), message, currentTraceId(), null);
	}

	public static ApiErrorResponse of(
			ErrorCode errorCode,
			String message,
			List<FieldError> fieldErrors
	) {
		List<FieldError> safeErrors =
				CollectionUtils.isEmpty(fieldErrors) ? null : List.copyOf(fieldErrors);
		return new ApiErrorResponse(errorCode.name(), message, currentTraceId(), safeErrors);
	}

	private static String currentTraceId() {
		String traceId = MDC.get(TraceConstants.TRACE_ID_MDC_KEY);
		return StringUtils.hasText(traceId) ? traceId : null;
	}
}
