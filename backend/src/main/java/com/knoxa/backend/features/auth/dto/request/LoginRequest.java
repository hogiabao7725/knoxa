package com.knoxa.backend.features.auth.dto.request;

import com.knoxa.backend.common.util.StringNormalizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must not exceed {max} characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(max = 72, message = "Password must not exceed {max} characters")
        String password
) {
    public LoginRequest {
        email = StringNormalizer.trimToLowerNull(email);
    }
}
