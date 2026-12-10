package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.DiscountType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponRequest(
        @Schema(example = "SPRING15")
        @NotBlank(message = "Coupon code is required")
        @Pattern(regexp = "^[A-Za-z0-9]{3,30}$", message = "Coupon code must be 3-30 letters or digits")
        String code,
        @Size(max = 200, message = "Description must be at most 200 characters") String description,
        @NotNull(message = "Discount type is required (PERCENTAGE or FIXED)") DiscountType discountType,
        @NotNull(message = "Discount value is required")
        @DecimalMin(value = "0.00", inclusive = false, message = "Discount value must be greater than zero")
        BigDecimal discountValue,
        @DecimalMin(value = "0.00", message = "Minimum order amount cannot be negative") BigDecimal minOrderAmount,
        @DecimalMin(value = "0.00", inclusive = false, message = "Max discount must be greater than zero") BigDecimal maxDiscount,
        @Schema(example = "2026-01-01") LocalDate validFrom,
        @Schema(example = "2027-12-31") @NotNull(message = "Expiration date is required") LocalDate expiresAt,
        @Min(value = 1, message = "Usage limit must be at least 1") Integer usageLimit
) {}
