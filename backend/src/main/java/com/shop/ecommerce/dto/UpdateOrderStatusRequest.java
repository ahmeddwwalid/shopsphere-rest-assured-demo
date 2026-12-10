package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @Schema(example = "CONFIRMED") @NotNull(message = "Status is required") OrderStatus status
) {}
