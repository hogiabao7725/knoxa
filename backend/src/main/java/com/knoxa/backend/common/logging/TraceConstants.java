package com.knoxa.backend.common.logging;

import lombok.experimental.UtilityClass;

@UtilityClass
public class TraceConstants {

	public static final String TRACE_ID_HEADER = "X-Trace-Id";
	public static final String TRACE_ID_MDC_KEY = "traceId";
}
