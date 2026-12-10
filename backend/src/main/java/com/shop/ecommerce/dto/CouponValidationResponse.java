package com.shop.ecommerce.dto;

import java.math.BigDecimal;

public record CouponValidationResponse(boolean valid, String message, String code, String discountType,
                                       BigDecimal discountValue, BigDecimal orderAmount, BigDecimal discount,
                                       BigDecimal finalAmount) {}
