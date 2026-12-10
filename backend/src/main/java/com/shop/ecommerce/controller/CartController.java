package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@Tag(name = "3. Shopping Cart")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) { this.cartService = cartService; }

    @GetMapping
    @Operation(summary = "Get the current user's cart (200, 401)")
    public CartResponse get(@AuthenticationPrincipal User user) {
        return cartService.getCart(user);
    }

    @PostMapping
    @Operation(summary = "Add a product to the cart; adds to the quantity if it is already there (201, 400, 401, 404, 409)")
    public ResponseEntity<CartResponse> add(@AuthenticationPrincipal User user, @Valid @RequestBody AddToCartRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.addItem(user, req));
    }

    @PutMapping("/{itemId}")
    @Operation(summary = "Change the quantity of a cart item (200, 400, 401, 404, 409)")
    public CartResponse update(@AuthenticationPrincipal User user, @PathVariable Long itemId,
                               @Valid @RequestBody UpdateCartItemRequest req) {
        return cartService.updateItem(user, itemId, req);
    }

    @DeleteMapping("/{itemId}")
    @Operation(summary = "Remove an item from the cart (200, 401, 404)")
    public CartResponse remove(@AuthenticationPrincipal User user, @PathVariable Long itemId) {
        return cartService.removeItem(user, itemId);
    }

    @DeleteMapping
    @Operation(summary = "Empty the cart (200, 401)")
    public CartResponse clear(@AuthenticationPrincipal User user) {
        return cartService.clear(user);
    }
}
