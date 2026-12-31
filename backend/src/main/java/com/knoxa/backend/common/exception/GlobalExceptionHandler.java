package com.knoxa.backend.common.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	// ==================================
	// Application Exception
	// ==================================
	@ExceptionHandler(AppException.class)
	public ResponseEntity<ApiErrorResponse> handleAppException(AppException ex) {
		ErrorCode errorCode = ex.getErrorCode();
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiErrorResponse.of(errorCode, ex.getMessage()));
	}

	// ==================================
	// Data Validation Exceptions
	// ==================================
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidationException(
			MethodArgumentNotValidException ex) {
		List<ApiErrorResponse.FieldError> fieldErrors =
				ex.getBindingResult().getFieldErrors().stream()
						.map(err -> new ApiErrorResponse.FieldError(err.getField(), err.getDefaultMessage()))
						.toList();
		return buildResponse(ErrorCode.VALIDATION_ERROR, fieldErrors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
			ConstraintViolationException ex) {
		List<ApiErrorResponse.FieldError> fieldErrors =
				ex.getConstraintViolations().stream()
						.map(violation ->
										new ApiErrorResponse.FieldError(
												extractFieldName(violation), violation.getMessage()))
						.toList();
		return buildResponse(ErrorCode.VALIDATION_ERROR, fieldErrors);
	}

	// ==================================
	// Malformed Request & Binding
	// ==================================
	@ExceptionHandler({
		HttpMessageNotReadableException.class,
		MethodArgumentTypeMismatchException.class,
		MissingServletRequestParameterException.class
	})
	public ResponseEntity<ApiErrorResponse> handleBadRequest() {
		return buildResponse(ErrorCode.INVALID_REQUEST);
	}

	// ==================================
	// Security Exceptions
	// ==================================
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthenticationException() {
		return buildResponse(ErrorCode.UNAUTHORIZED);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiErrorResponse> handleAccessDeniedException() {
		return buildResponse(ErrorCode.FORBIDDEN);
	}

	// ==================================
	// Resource Not Found
	// ==================================
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNoResourceFound() {
		return buildResponse(ErrorCode.RESOURCE_NOT_FOUND);
	}

	// ==================================
	// HTTP Method & Media Type
	// ==================================
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiErrorResponse> handleMethodNotSupported() {
		return buildResponse(ErrorCode.METHOD_NOT_ALLOWED);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ApiErrorResponse> handleMediaTypeNotSupported() {
		return buildResponse(ErrorCode.UNSUPPORTED_MEDIA_TYPE);
	}

	// ==================================
	// Fallback Exception
	// ==================================
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleAll() {
		return buildResponse(ErrorCode.INTERNAL_SERVER_ERROR);
	}

	// ==================================
	// Helpers
	// ==================================
	private ResponseEntity<ApiErrorResponse> buildResponse(ErrorCode errorCode) {
		return ResponseEntity.status(errorCode.getHttpStatus())
				.contentType(MediaType.APPLICATION_JSON)
				.body(ApiErrorResponse.of(errorCode, errorCode.getDefaultMessage()));
	}

	private ResponseEntity<ApiErrorResponse> buildResponse(
			ErrorCode errorCode, List<ApiErrorResponse.FieldError> fieldErrors) {
		return ResponseEntity.status(errorCode.getHttpStatus())
				.contentType(MediaType.APPLICATION_JSON)
				.body(ApiErrorResponse.of(errorCode, errorCode.getDefaultMessage(), fieldErrors));
	}

	private String extractFieldName(ConstraintViolation<?> violation) {
		String path = violation.getPropertyPath().toString();
		int lastDot = path.lastIndexOf('.');
		return lastDot >= 0 ? path.substring(lastDot + 1) : path;
	}
}
