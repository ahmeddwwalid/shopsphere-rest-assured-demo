package com.shop.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CouponValidateRequest(
        @Schema(example = "SAVE20") @NotBlank(message = "Coupon code is required") @Size(max = 30, message = "Coupon code must be at most 30 characters") String code,
        @Schema(example = "3000.00") @NotNull(message = "Order amount is required")
        @DecimalMin(value = "0.00", inclusive = false, message = "Order amount must be greater than zero")
        BigDecimal orderAmount
) {}
