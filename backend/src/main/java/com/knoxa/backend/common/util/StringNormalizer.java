package com.knoxa.backend.common.util;

import java.util.Locale;

public final class StringNormalizer {

	private StringNormalizer() {}

	public static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String normalized = value.strip();
		return normalized.isEmpty() ? null : normalized;
	}

	public static String trimToLowerNull(String value) {
		String normalized = trimToNull(value);
		return normalized != null ? normalized.toLowerCase(Locale.ROOT) : null;
	}
}
