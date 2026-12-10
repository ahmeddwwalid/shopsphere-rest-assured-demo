package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coupons")
@Tag(name = "5. Coupons")
public class CouponController {
    private final CouponService couponService;

    public CouponController(CouponService couponService) { this.couponService = couponService; }

    @PostMapping("/validate")
    @Operation(summary = "Check a coupon against an order amount and return the discount (200, 400, 404, 409)")
    public CouponValidationResponse validate(@Valid @RequestBody CouponValidateRequest req) {
        return couponService.validate(req.code(), req.orderAmount());
    }

    @GetMapping
    @Operation(summary = "List all coupons - ADMIN (200, 401, 403)")
    public List<CouponResponse> list() {
        return couponService.list();
    }

    @PostMapping
    @Operation(summary = "Create a coupon - ADMIN (201, 400 invalid dates/values, 401, 403, 409 duplicate code)")
    public ResponseEntity<CouponResponse> create(@Valid @RequestBody CouponRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(couponService.create(req));
    }
}
