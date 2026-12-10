package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.Cart;
import com.shop.ecommerce.entity.CartItem;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ConflictException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CartRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class CartService {
    public static final int MAX_QUANTITY_PER_ITEM = 10;

    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final ProductService productService;

    public CartService(CartRepository cartRepository, UserRepository userRepository, ProductService productService) {
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
        this.productService = productService;
    }

    Cart cartOf(User user) {
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            User managed = userRepository.getReferenceById(user.getId());
            return cartRepository.save(new Cart(managed));
        });
    }

    @Transactional
    public CartResponse getCart(User user) {
        return toResponse(cartOf(user));
    }

    @Transactional
    public CartResponse addItem(User user, AddToCartRequest req) {
        Cart cart = cartOf(user);
        Product product = productService.findActive(req.productId());
        if (product.getStock() == 0) throw new ConflictException("Product '" + product.getName() + "' is out of stock");

        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(product.getId())).findFirst().orElse(null);
        int newQty = req.quantity() + (existing == null ? 0 : existing.getQuantity());
        checkQuantity(product, newQty);

        if (existing == null) cart.getItems().add(new CartItem(cart, product, newQty));
        else existing.setQuantity(newQty);
        return toResponse(cartRepository.saveAndFlush(cart));
    }

    @Transactional
    public CartResponse updateItem(User user, Long itemId, UpdateCartItemRequest req) {
        Cart cart = cartOf(user);
        CartItem item = findItem(cart, itemId);
        checkQuantity(item.getProduct(), req.quantity());
        item.setQuantity(req.quantity());
        return toResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(User user, Long itemId) {
        Cart cart = cartOf(user);
        cart.getItems().remove(findItem(cart, itemId));
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse clear(User user) {
        Cart cart = cartOf(user);
        cart.getItems().clear();
        return toResponse(cartRepository.save(cart));
    }

    private CartItem findItem(Cart cart, Long itemId) {
        return cart.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id " + itemId));
    }

    private void checkQuantity(Product product, int qty) {
        if (qty > MAX_QUANTITY_PER_ITEM)
            throw new BadRequestException("Quantity must not exceed " + MAX_QUANTITY_PER_ITEM + " per item");
        if (qty > product.getStock())
            throw new ConflictException("Insufficient stock for '" + product.getName() + "'. Available: " + product.getStock());
    }

    CartResponse toResponse(Cart cart) {
        var items = cart.getItems().stream().map(i -> new CartItemResponse(i.getId(), i.getProduct().getId(),
                i.getProduct().getName(), i.getProduct().getImageUrl(), i.getProduct().getPrice(), i.getQuantity(),
                Money.of(i.getProduct().getPrice().multiply(BigDecimal.valueOf(i.getQuantity()))),
                i.getProduct().getStock())).toList();
        BigDecimal subtotal = Money.of(items.stream().map(CartItemResponse::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add));
        int totalItems = items.stream().mapToInt(CartItemResponse::quantity).sum();
        return new CartResponse(cart.getId(), items, totalItems, subtotal);
    }
}
