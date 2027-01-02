package com.knoxa.backend.features.auth.dto.request;

import com.knoxa.backend.common.util.StringNormalizer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
		@NotBlank(message = "Display name is required")
		@Size(max = 100, message = "Display name must not exceed {max} characters")
		String displayName,

		@NotBlank(message = "Username is required")
		@Pattern(
				regexp = "^[a-z0-9._-]{3,50}$",
				message = "Username must be 3 to 50 characters using lowercase letters, digits, dots, hyphens, or underscores")
		String username,

		@Size(max = 500, message = "Bio must not exceed {max} characters")
		String bio
) {
	public UpdateProfileRequest {
		displayName = StringNormalizer.trimToNull(displayName);
		username = StringNormalizer.trimToLowerNull(username);
		bio = StringNormalizer.trimToNull(bio);
	}
}
