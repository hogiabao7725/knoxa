package com.knoxa.backend.infra.security.config;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(@NotEmpty List<String> allowedOrigins) {

	public CorsProperties {
		if (allowedOrigins != null) {
			allowedOrigins = allowedOrigins.stream().map(String::trim).toList();
		}
	}
}
