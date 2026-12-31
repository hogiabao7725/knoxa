package com.knoxa.backend.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

public class MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String> {

	private int maxBytes;

	@Override
	public void initialize(MaxUtf8Bytes annotation) {
		this.maxBytes = annotation.value();
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		if (value.length() > maxBytes) {
			return false;
		}
		return value.getBytes(StandardCharsets.UTF_8).length <= maxBytes;
	}
}
