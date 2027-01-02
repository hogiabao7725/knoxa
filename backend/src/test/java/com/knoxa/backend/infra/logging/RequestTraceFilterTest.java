package com.knoxa.backend.infra.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.knoxa.backend.common.logging.TraceConstants;
import jakarta.servlet.FilterChain;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestTraceFilterTest {

	private final RequestTraceFilter filter = new RequestTraceFilter();

	@AfterEach
	void tearDown() {
		MDC.clear();
	}

	@Test
	void doFilter_WhenTraceIdHeaderMissing_ShouldGenerateTraceIdAndClearMdc() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/me");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> mdcInsideChain = new AtomicReference<>();

		FilterChain chain =
				(req, res) -> mdcInsideChain.set(MDC.get(TraceConstants.TRACE_ID_MDC_KEY));

		filter.doFilter(request, response, chain);

		String responseTraceId = response.getHeader(TraceConstants.TRACE_ID_HEADER);
		assertThat(responseTraceId).isNotBlank();
		assertThat(UUID.fromString(responseTraceId)).isNotNull();
		assertThat(mdcInsideChain.get()).isEqualTo(responseTraceId);
		assertThat(MDC.get(TraceConstants.TRACE_ID_MDC_KEY)).isNull();
	}

	@Test
	void doFilter_WhenTraceIdHeaderValid_ShouldReuseTraceIdAndSetResponseHeader() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
		request.addHeader(TraceConstants.TRACE_ID_HEADER, "req_abc-123.xyz");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> mdcInsideChain = new AtomicReference<>();

		FilterChain chain =
				(req, res) -> mdcInsideChain.set(MDC.get(TraceConstants.TRACE_ID_MDC_KEY));

		filter.doFilter(request, response, chain);

		assertThat(mdcInsideChain.get()).isEqualTo("req_abc-123.xyz");
		assertThat(response.getHeader(TraceConstants.TRACE_ID_HEADER)).isEqualTo("req_abc-123.xyz");
		assertThat(MDC.get(TraceConstants.TRACE_ID_MDC_KEY)).isNull();
	}

	@Test
	void doFilter_WhenTraceIdHeaderInvalid_ShouldGenerateNewTraceId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/me");
		request.addHeader(TraceConstants.TRACE_ID_HEADER, "bad\r\nheader-value");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> mdcInsideChain = new AtomicReference<>();

		FilterChain chain =
				(req, res) -> mdcInsideChain.set(MDC.get(TraceConstants.TRACE_ID_MDC_KEY));

		filter.doFilter(request, response, chain);

		String responseTraceId = response.getHeader(TraceConstants.TRACE_ID_HEADER);
		assertThat(responseTraceId).isNotBlank().isNotEqualTo("bad\r\nheader-value");
		assertThat(UUID.fromString(responseTraceId)).isNotNull();
		assertThat(mdcInsideChain.get()).isEqualTo(responseTraceId);
		assertThat(MDC.get(TraceConstants.TRACE_ID_MDC_KEY)).isNull();
	}

	@Test
	void doFilter_WhenDownstreamThrowsException_ShouldClearMdc() {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/boom");
		MockHttpServletResponse response = new MockHttpServletResponse();
		FilterChain chain =
				(req, res) -> {
					throw new IllegalStateException("boom");
				};

		assertThatThrownBy(() -> filter.doFilter(request, response, chain))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("boom");

		assertThat(response.getHeader(TraceConstants.TRACE_ID_HEADER)).isNotBlank();
		assertThat(MDC.get(TraceConstants.TRACE_ID_MDC_KEY)).isNull();
	}
}
