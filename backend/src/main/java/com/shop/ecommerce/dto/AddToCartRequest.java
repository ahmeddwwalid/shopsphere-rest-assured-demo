package com.shop.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record AddToCartRequest(
        @Schema(example = "1") @NotNull(message = "Product id is required") @Positive(message = "Product id must be positive") Long productId,
        @Schema(example = "2") @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 10, message = "Quantity must not exceed 10 per item")
        Integer quantity
) {}
