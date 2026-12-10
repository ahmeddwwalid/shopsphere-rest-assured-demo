package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record CreateOrderRequest(
        @Schema(example = "12 Tahrir Street, Cairo, Egypt")
        @NotBlank(message = "Shipping address is required")
        @Size(min = 10, max = 255, message = "Shipping address must be between 10 and 255 characters")
        String shippingAddress,

        @Schema(example = "CARD")
        @NotNull(message = "Payment method is required (CARD or CASH_ON_DELIVERY)")
        PaymentMethod paymentMethod,

        @Schema(example = "WELCOME10", nullable = true)
        @Size(max = 30, message = "Coupon code must be at most 30 characters")
        String couponCode
) {}
