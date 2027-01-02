package com.knoxa.backend.common.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Set<ErrorCode> WARN_ERROR_CODES = Set.of(
					ErrorCode.FORBIDDEN,
					ErrorCode.AUTH_ACCOUNT_LOCKED,
					ErrorCode.AUTH_REFRESH_TOKEN_REUSED,
					ErrorCode.AUTH_TOO_MANY_ATTEMPTS
	);

	// ==================================
	// Application Exception
	// ==================================
	@ExceptionHandler(AppException.class)
	public ResponseEntity<ApiErrorResponse> handleAppException(AppException ex) {
		ErrorCode errorCode = ex.getErrorCode();
		if (errorCode.getHttpStatus().is5xxServerError()) {
			log.error("Application error [{}]: {}", errorCode.name(), ex.getMessage(), ex);
		} else if (WARN_ERROR_CODES.contains(errorCode)) {
			log.warn("Application error [{}]", errorCode.name());
		} else {
			log.debug("Application error [{}]", errorCode.name());
		}
		return buildResponse(errorCode, ex.getMessage(), null);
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
		log.debug("Request validation failed: {} field error(s)", fieldErrors.size());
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
		log.debug("Constraint violation: {} error(s)", fieldErrors.size());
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
	public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception ex) {
		log.debug("Malformed request: {}", ex.getClass().getSimpleName());
		return buildResponse(ErrorCode.INVALID_REQUEST);
	}

	// ==================================
	// Security Exceptions
	// ==================================
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthenticationException(AuthenticationException ex) {
		log.debug("Authentication failed: {}", ex.getClass().getSimpleName());
		return buildResponse(ErrorCode.UNAUTHORIZED);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiErrorResponse> handleAccessDeniedException(AccessDeniedException ex) {
		log.warn("Access denied: {}", ex.getClass().getSimpleName());
		return buildResponse(ErrorCode.FORBIDDEN);
	}

	// ==================================
	// Resource Not Found
	// ==================================
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
		log.debug("Resource not found: {}", ex.getClass().getSimpleName());
		return buildResponse(ErrorCode.RESOURCE_NOT_FOUND);
	}

	// ==================================
	// HTTP Method & Media Type
	// ==================================
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
		log.debug("Method not allowed: {}", ex.getMethod());
		return buildResponse(ErrorCode.METHOD_NOT_ALLOWED);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ApiErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
		log.debug("Unsupported media type: {}", ex.getContentType());
		return buildResponse(ErrorCode.UNSUPPORTED_MEDIA_TYPE);
	}

	// ==================================
	// Fallback Exception
	// ==================================
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleAll(Exception ex) {
		log.error("Unhandled exception", ex);
		return buildResponse(ErrorCode.INTERNAL_SERVER_ERROR);
	}

	// ==================================
	// Helpers
	// ==================================
	private ResponseEntity<ApiErrorResponse> buildResponse(ErrorCode errorCode) {
		return buildResponse(errorCode, errorCode.getDefaultMessage(), null);
	}

	private ResponseEntity<ApiErrorResponse> buildResponse(
			ErrorCode errorCode, List<ApiErrorResponse.FieldError> fieldErrors) {
		return buildResponse(errorCode, errorCode.getDefaultMessage(), fieldErrors);
	}

	private ResponseEntity<ApiErrorResponse> buildResponse(
			ErrorCode errorCode, String message, List<ApiErrorResponse.FieldError> fieldErrors) {
		return ResponseEntity.status(errorCode.getHttpStatus())
				.contentType(MediaType.APPLICATION_JSON)
				.body(ApiErrorResponse.of(errorCode, message, fieldErrors));
	}

	private String extractFieldName(ConstraintViolation<?> violation) {
		String path = violation.getPropertyPath().toString();
		int lastDot = path.lastIndexOf('.');
		return lastDot >= 0 ? path.substring(lastDot + 1) : path;
	}
}
