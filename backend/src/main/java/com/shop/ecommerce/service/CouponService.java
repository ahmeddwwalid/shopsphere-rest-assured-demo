package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CouponRequest;
import com.shop.ecommerce.dto.CouponResponse;
import com.shop.ecommerce.dto.CouponValidationResponse;
import com.shop.ecommerce.entity.Coupon;
import com.shop.ecommerce.entity.DiscountType;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ConflictException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CouponRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class CouponService {
    private final CouponRepository couponRepository;
    private final Clock clock;

    /**
     * DEMO ONLY. When true, the minimum-order check uses ">" instead of ">=" (an off-by-one boundary defect),
     * so a boundary-value test can be shown failing during the live demo. Default: false.
     */
    private final boolean injectBoundaryDefect;

    public CouponService(CouponRepository couponRepository, Clock clock,
                         @Value("${app.demo.inject-boundary-defect:false}") boolean injectBoundaryDefect) {
        this.couponRepository = couponRepository;
        this.clock = clock;
        this.injectBoundaryDefect = injectBoundaryDefect;
    }

    @Transactional(readOnly = true)
    public CouponValidationResponse validate(String code, BigDecimal orderAmount) {
        Coupon c = checkUsable(code, orderAmount);
        BigDecimal discount = calculateDiscount(c, orderAmount);
        return new CouponValidationResponse(true, "Coupon applied successfully", c.getCode(), c.getDiscountType().name(),
                c.getDiscountValue(), Money.of(orderAmount), discount, Money.of(orderAmount.subtract(discount)));
    }

    /** Throws a meaningful error for every reason a coupon cannot be used. */
    Coupon checkUsable(String code, BigDecimal orderAmount) {
        Coupon c = couponRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Coupon '" + code.trim() + "' does not exist"));
        LocalDate today = LocalDate.now(clock);
        if (!c.isActive()) throw new BadRequestException("Coupon '" + c.getCode() + "' is inactive");
        if (today.isBefore(c.getValidFrom()))
            throw new BadRequestException("Coupon '" + c.getCode() + "' is not valid until " + c.getValidFrom());
        if (today.isAfter(c.getExpiresAt()))
            throw new BadRequestException("Coupon '" + c.getCode() + "' expired on " + c.getExpiresAt());
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit())
            throw new ConflictException("Coupon '" + c.getCode() + "' has reached its usage limit");
        boolean meetsMinimum = injectBoundaryDefect
                ? orderAmount.compareTo(c.getMinOrderAmount()) > 0
                : orderAmount.compareTo(c.getMinOrderAmount()) >= 0;
        if (!meetsMinimum)
            throw new BadRequestException("Order amount must be at least " + Money.of(c.getMinOrderAmount())
                    + " to use coupon '" + c.getCode() + "'");
        return c;
    }

    /** PERCENTAGE: amount * value / 100, capped by maxDiscount. FIXED: value. Never more than the order amount. */
    BigDecimal calculateDiscount(Coupon c, BigDecimal orderAmount) {
        BigDecimal discount;
        if (c.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = orderAmount.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (c.getMaxDiscount() != null && discount.compareTo(c.getMaxDiscount()) > 0) discount = c.getMaxDiscount();
        } else {
            discount = c.getDiscountValue();
        }
        if (discount.compareTo(orderAmount) > 0) discount = orderAmount;
        return Money.of(discount);
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> list() {
        return couponRepository.findAll().stream().map(c -> CouponResponse.from(c, state(c))).toList();
    }

    @Transactional
    public CouponResponse create(CouponRequest req) {
        if (couponRepository.existsByCodeIgnoreCase(req.code()))
            throw new ConflictException("Coupon code '" + req.code().toUpperCase() + "' already exists");
        LocalDate today = LocalDate.now(clock);
        LocalDate from = req.validFrom() == null ? today : req.validFrom();
        if (req.expiresAt().isBefore(today)) throw new BadRequestException("Expiration date cannot be in the past");
        if (req.expiresAt().isBefore(from)) throw new BadRequestException("Expiration date must be on or after the start date");
        if (req.discountType() == DiscountType.PERCENTAGE && req.discountValue().compareTo(BigDecimal.valueOf(100)) > 0)
            throw new BadRequestException("Percentage discount cannot exceed 100");
        Coupon c = new Coupon(req.code().toUpperCase(), req.description(), req.discountType(), Money.of(req.discountValue()),
                req.minOrderAmount() == null ? Money.of("0") : Money.of(req.minOrderAmount()),
                req.maxDiscount() == null ? null : Money.of(req.maxDiscount()), from, req.expiresAt(), req.usageLimit(), 0);
        couponRepository.save(c);
        return CouponResponse.from(c, state(c));
    }

    private String state(Coupon c) {
        LocalDate today = LocalDate.now(clock);
        if (!c.isActive()) return "INACTIVE";
        if (today.isAfter(c.getExpiresAt())) return "EXPIRED";
        if (today.isBefore(c.getValidFrom())) return "SCHEDULED";
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit()) return "USED_UP";
        return "ACTIVE";
    }
}
