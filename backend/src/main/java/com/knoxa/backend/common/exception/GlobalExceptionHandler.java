package com.knoxa.backend.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(AppException.class)
	public ResponseEntity<ApiErrorResponse> handleAppException(
			AppException ex, HttpServletRequest request) {
		ErrorCode errorCode = ex.getErrorCode();
		if (errorCode.getHttpStatus().is5xxServerError()) {
			log.error(
					"Application error [{}] on {} {}: {}",
					errorCode.getCode(),
					request.getMethod(),
					request.getRequestURI(),
					ex.getMessage(),
					ex);
		} else {
			log.warn(
					"Application error [{}] on {} {}: {}",
					errorCode.getCode(),
					request.getMethod(),
					request.getRequestURI(),
					ex.getMessage());
		}
		ApiErrorResponse body =
				ApiErrorResponse.of(errorCode, ex.getMessage(), request.getRequestURI());
		return ResponseEntity.status(errorCode.getHttpStatus()).body(body);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidationException(
			MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<ApiErrorResponse.FieldError> fieldErrors =
				ex.getBindingResult().getFieldErrors().stream()
						.map(err -> new ApiErrorResponse.FieldError(err.getField(), err.getDefaultMessage()))
						.toList();
		ApiErrorResponse body =
				ApiErrorResponse.of(
						ErrorCode.VALIDATION_ERROR,
						ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
						request.getRequestURI(),
						fieldErrors);
		return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.getHttpStatus()).body(body);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
			ConstraintViolationException ex, HttpServletRequest request) {
		List<ApiErrorResponse.FieldError> fieldErrors =
				ex.getConstraintViolations().stream()
						.map(
								violation ->
										new ApiErrorResponse.FieldError(
												extractFieldName(violation), violation.getMessage()))
						.toList();
		ApiErrorResponse body =
				ApiErrorResponse.of(
						ErrorCode.VALIDATION_ERROR,
						ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
						request.getRequestURI(),
						fieldErrors);
		return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.getHttpStatus()).body(body);
	}

	@ExceptionHandler({
		HttpMessageNotReadableException.class,
		MethodArgumentTypeMismatchException.class,
		MissingServletRequestParameterException.class
	})
	public ResponseEntity<ApiErrorResponse> handleBadRequest(
			Exception ex, HttpServletRequest request) {
		log.warn(
				"Malformed request on {} {}: {}",
				request.getMethod(),
				request.getRequestURI(),
				ex.getMessage());
		ApiErrorResponse body =
				ApiErrorResponse.of(
						ErrorCode.INVALID_REQUEST,
						ErrorCode.INVALID_REQUEST.getDefaultMessage(),
						request.getRequestURI());
		return ResponseEntity.status(ErrorCode.INVALID_REQUEST.getHttpStatus()).body(body);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNoResourceFound(
			NoResourceFoundException ex, HttpServletRequest request) {
		ApiErrorResponse body =
				ApiErrorResponse.of(
						ErrorCode.RESOURCE_NOT_FOUND,
						ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage(),
						request.getRequestURI());
		return ResponseEntity.status(ErrorCode.RESOURCE_NOT_FOUND.getHttpStatus()).body(body);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
			Exception ex, HttpServletRequest request) {
		log.error(
				"Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		ApiErrorResponse body =
				ApiErrorResponse.of(
						ErrorCode.INTERNAL_SERVER_ERROR,
						ErrorCode.INTERNAL_SERVER_ERROR.getDefaultMessage(),
						request.getRequestURI());
		return ResponseEntity.status(ErrorCode.INTERNAL_SERVER_ERROR.getHttpStatus()).body(body);
	}

	private String extractFieldName(ConstraintViolation<?> violation) {
		String path = violation.getPropertyPath().toString();
		int lastDot = path.lastIndexOf('.');
		return lastDot >= 0 ? path.substring(lastDot + 1) : path;
	}
}
