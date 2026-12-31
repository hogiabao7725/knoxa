package com.knoxa.backend.infra.security.config;

import java.util.List;

import lombok.experimental.UtilityClass;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

@UtilityClass
public class SecurityConstants {

    public static final List<String> CORS_ALLOWED_METHODS = List.of(
            HttpMethod.GET.name(),
            HttpMethod.POST.name(),
            HttpMethod.PUT.name(),
            HttpMethod.PATCH.name(),
            HttpMethod.DELETE.name(),
            HttpMethod.OPTIONS.name()
    );

    public static final List<String> CORS_ALLOWED_HEADERS = List.of(
			HttpHeaders.AUTHORIZATION,
			HttpHeaders.CONTENT_TYPE,
			HttpHeaders.ACCEPT
	);

    public static final long CORS_MAX_AGE_SECS = 3600L;
}
