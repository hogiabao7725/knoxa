package com.knoxa.backend.infra.security.config;

import lombok.experimental.UtilityClass;

@UtilityClass
public class SecurityEndpoints {

	public static final String[] PUBLIC = {
		"/auth/register",
		"/auth/login",
		"/auth/refresh",
		"/auth/logout",
		"/swagger-ui/**",
		"/swagger-ui.html",
		"/v3/api-docs/**"
	};

	public static final String[] ADMIN = {"/admin/**"};
}
