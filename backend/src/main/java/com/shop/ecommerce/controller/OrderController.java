package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "4. Orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) { this.orderService = orderService; }

    @PostMapping
    @Operation(summary = "Place an order from the cart (201, 400 empty cart / invalid coupon, 401, 404 coupon, 409 stock)")
    public ResponseEntity<OrderResponse> create(@AuthenticationPrincipal User user, @Valid @RequestBody CreateOrderRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(user, req));
    }

    @GetMapping
    @Operation(summary = "List my orders, newest first. Admins can pass all=true to see every order (200, 401, 403)")
    public List<OrderResponse> list(@AuthenticationPrincipal User user, @RequestParam(defaultValue = "false") boolean all) {
        return orderService.list(user, all);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one order (200, 401, 403 not your order, 404)")
    public OrderResponse get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return orderService.get(user, id);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel my order if it is PENDING or CONFIRMED; stock is restored (200, 401, 403, 404, 409)")
    public OrderResponse cancel(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return orderService.cancel(user, id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Move an order to its next status - ADMIN (200, 400, 401, 403, 404, 409 invalid transition)")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest req) {
        return orderService.updateStatus(id, req.status());
    }
}
