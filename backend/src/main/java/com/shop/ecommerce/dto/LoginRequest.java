package com.shop.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "john@shop.com") @NotBlank(message = "Email is required") @Email(message = "Email format is invalid") String email,
        @Schema(example = "John@1234") @NotBlank(message = "Password is required") String password
) {}
