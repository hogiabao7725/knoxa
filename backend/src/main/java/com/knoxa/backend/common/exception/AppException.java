package com.knoxa.backend.common.exception;

import java.util.Objects;
import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

	private final ErrorCode errorCode;

	public AppException(ErrorCode errorCode) {
		this(errorCode, null, null);
	}

	public AppException(ErrorCode errorCode, String message) {
		this(errorCode, message, null);
	}

	public AppException(ErrorCode errorCode, String message, Throwable cause) {
		super(resolveMessage(errorCode, message), cause);
		this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
	}

	private static String resolveMessage(ErrorCode errorCode, String message) {
		Objects.requireNonNull(errorCode, "errorCode must not be null");
		return (message != null && !message.isBlank()) ? message : errorCode.getDefaultMessage();
	}
}
