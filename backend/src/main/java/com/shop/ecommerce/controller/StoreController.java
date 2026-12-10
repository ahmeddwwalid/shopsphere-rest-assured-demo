package com.shop.ecommerce.controller;

import com.shop.ecommerce.service.CartService;
import com.shop.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@Tag(name = "0. Store")
public class StoreController {

    public record StoreInfo(String currency, BigDecimal freeShippingThreshold, BigDecimal shippingFee, int maxQuantityPerItem) {}

    @GetMapping("/api/store")
    @Operation(summary = "Store settings: currency, shipping rule and cart limits (public)")
    public StoreInfo info() {
        return new StoreInfo(OrderService.CURRENCY, OrderService.FREE_SHIPPING_THRESHOLD, OrderService.SHIPPING_FEE,
                CartService.MAX_QUANTITY_PER_ITEM);
    }
}
