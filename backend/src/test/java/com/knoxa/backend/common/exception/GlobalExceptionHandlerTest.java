package com.knoxa.backend.common.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.knoxa.backend.common.logging.TraceConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@SuppressWarnings("unused")
class GlobalExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc =
				MockMvcBuilders.standaloneSetup(new TestController())
						.setControllerAdvice(new GlobalExceptionHandler())
						.build();
	}

	@AfterEach
	void tearDown() {
		MDC.clear();
	}

	@Test
	void handleAppException_WhenResourceNotFound_ShouldReturn404AndErrorResponse() throws Exception {
		mockMvc.perform(get("/test/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
				.andExpect(jsonPath("$.message").value("Collection not found"))
				.andExpect(jsonPath("$.traceId").doesNotExist())
				.andExpect(jsonPath("$.fieldErrors").doesNotExist());
	}

	@Test
	void handleAppException_WhenTraceIdPresentInMdc_ShouldIncludeTraceIdInResponse() throws Exception {
		MDC.put(TraceConstants.TRACE_ID_MDC_KEY, "trace-123");

		mockMvc.perform(get("/test/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
				.andExpect(jsonPath("$.traceId").value("trace-123"));
	}

	@Test
	void handleValidationException_WhenPayloadInvalid_ShouldReturn400WithFieldErrors() throws Exception {
		mockMvc.perform(
						post("/test/validate")
								.contentType(MediaType.APPLICATION_JSON)
								.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
				.andExpect(jsonPath("$.fieldErrors[0].message").exists());
	}

	@Test
	void handleBadRequest_WhenJsonMalformed_ShouldReturn400InvalidRequest() throws Exception {
		mockMvc.perform(
						post("/test/validate")
								.contentType(MediaType.APPLICATION_JSON)
								.content("{invalid-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void handleBadRequest_WhenPathVariableTypeMismatch_ShouldReturn400InvalidRequest() throws Exception {
		mockMvc.perform(get("/test/items/not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void handleMethodNotSupported_WhenHttpMethodNotAllowed_ShouldReturn405() throws Exception {
		mockMvc.perform(get("/test/validate"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void handleMediaTypeNotSupported_WhenContentTypeTextPlain_ShouldReturn415() throws Exception {
		mockMvc.perform(
						post("/test/validate")
								.contentType(MediaType.TEXT_PLAIN)
								.content("hello"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
	}

	@Test
	void handleAuthenticationException_WhenUnauthenticated_ShouldReturn401() throws Exception {
		mockMvc.perform(get("/test/unauthorized"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void handleAccessDeniedException_WhenForbidden_ShouldReturn403() throws Exception {
		mockMvc.perform(get("/test/forbidden"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void handleAll_WhenUnhandledErrorOccurs_ShouldReturn500WithoutLeakingDetails() throws Exception {
		MDC.put(TraceConstants.TRACE_ID_MDC_KEY, "trace-500");

		mockMvc.perform(get("/test/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
				.andExpect(jsonPath("$.message").value("An unexpected error occurred"))
				.andExpect(jsonPath("$.traceId").value("trace-500"))
				.andExpect(jsonPath("$.message", not(containsString("secret-db-password"))));
	}

	record SamplePayload(@NotBlank String name) {
	}

	@RestController
	@RequestMapping("/test")
	static class TestController {

		@GetMapping("/not-found")
		void notFound() {
			throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Collection not found");
		}

		@PostMapping("/validate")
		void validate(@Valid @RequestBody SamplePayload payload) {
			// validation trigger
		}

		@GetMapping("/items/{id}")
		void itemById(@PathVariable UUID id) {
			// type mismatch trigger
		}

		@GetMapping("/boom")
		void boom() {
			throw new IllegalStateException("secret-db-password leaked");
		}

		@GetMapping("/unauthorized")
		void unauthorized() {
			throw new BadCredentialsException("Bad credentials");
		}

		@GetMapping("/forbidden")
		void forbidden() {
			throw new AccessDeniedException("Forbidden");
		}
	}
}
