package com.knoxa.backend.common.exception;

import lombok.Getter;
import org.springframework.util.StringUtils;

@Getter
public class AppException extends RuntimeException {

	private final ErrorCode errorCode;

	public AppException(ErrorCode errorCode) {
		super(errorCode.getDefaultMessage());
		this.errorCode = errorCode;
	}

	public AppException(ErrorCode errorCode, String message) {
		super(StringUtils.hasText(message) ? message : errorCode.getDefaultMessage());
		this.errorCode = errorCode;
	}

	public AppException(ErrorCode errorCode, Throwable cause) {
		super(errorCode.getDefaultMessage(), cause);
		this.errorCode = errorCode;
	}

	public AppException(ErrorCode errorCode, String message, Throwable cause) {
		super(StringUtils.hasText(message) ? message : errorCode.getDefaultMessage(), cause);
		this.errorCode = errorCode;
	}
}
