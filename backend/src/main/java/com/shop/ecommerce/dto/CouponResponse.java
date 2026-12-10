package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Coupon;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponResponse(Long id, String code, String description, String discountType, BigDecimal discountValue,
                             BigDecimal minOrderAmount, BigDecimal maxDiscount, LocalDate validFrom, LocalDate expiresAt,
                             Integer usageLimit, Integer usedCount, boolean active, String state) {
    public static CouponResponse from(Coupon c, String state) {
        return new CouponResponse(c.getId(), c.getCode(), c.getDescription(), c.getDiscountType().name(),
                c.getDiscountValue(), c.getMinOrderAmount(), c.getMaxDiscount(), c.getValidFrom(), c.getExpiresAt(),
                c.getUsageLimit(), c.getUsedCount(), c.isActive(), state);
    }
}
