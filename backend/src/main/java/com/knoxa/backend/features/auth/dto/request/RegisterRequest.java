package com.knoxa.backend.features.auth.dto.request;

import com.knoxa.backend.common.util.StringNormalizer;
import com.knoxa.backend.common.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must not exceed {max} characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 72, message = "Password must be between {min} and {max} characters")
        @MaxUtf8Bytes(value = 72, message = "Password must not exceed {value} bytes")
        String password,

        @NotBlank(message = "Display name is required")
        @Size(max = 100, message = "Display name must not exceed {max} characters")
        String displayName
) {
    public RegisterRequest {
        email = StringNormalizer.trimToLowerNull(email);
        displayName = StringNormalizer.trimToNull(displayName);
    }
}
