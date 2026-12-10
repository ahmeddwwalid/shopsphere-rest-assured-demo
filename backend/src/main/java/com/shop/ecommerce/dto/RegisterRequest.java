package com.shop.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record RegisterRequest(
        @Schema(example = "Mona Ali")
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 60, message = "Full name must be between 2 and 60 characters")
        String fullName,

        @Schema(example = "mona@example.com")
        @NotBlank(message = "Email is required")
        @Email(message = "Email format is invalid")
        @Size(max = 120, message = "Email must be at most 120 characters")
        String email,

        @Schema(example = "Mona@1234")
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 64, message = "Password must be between 8 and 64 characters")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$",
                message = "Password must contain at least one uppercase letter, one lowercase letter and one digit")
        String password
) {}
