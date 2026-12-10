package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CreateOrderRequest;
import com.shop.ecommerce.dto.OrderResponse;
import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.exception.*;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {
    public static final String CURRENCY = "EGP";
    /** Orders whose amount after discount is below this pay a flat shipping fee. */
    public static final BigDecimal FREE_SHIPPING_THRESHOLD = Money.of("2500.00");
    public static final BigDecimal SHIPPING_FEE = Money.of("85.00");

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CartService cartService;
    private final CouponService couponService;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository,
                        CartService cartService, CouponService couponService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.cartService = cartService;
        this.couponService = couponService;
    }

    /**
     * Checkout: total = subtotal - discount + shipping.
     * Re-checks stock and coupon, decrements stock, increments coupon usage and empties the cart in one transaction.
     */
    @Transactional
    public OrderResponse placeOrder(User user, CreateOrderRequest req) {
        Cart cart = cartService.cartOf(user);
        if (cart.getItems().isEmpty()) throw new BadRequestException("Cannot place an order with an empty cart");

        Order order = new Order();
        order.setUser(userRepository.getReferenceById(user.getId()));
        order.setPaymentMethod(req.paymentMethod());
        order.setShippingAddress(req.shippingAddress().trim());
        order.setOrderNumber(generateOrderNumber());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem ci : cart.getItems()) {
            Product p = ci.getProduct();
            if (!p.isActive()) throw new ConflictException("Product '" + p.getName() + "' is no longer available");
            if (ci.getQuantity() > p.getStock())
                throw new ConflictException("Insufficient stock for '" + p.getName() + "'. Available: " + p.getStock());
            OrderItem oi = new OrderItem(order, p, ci.getQuantity());
            order.getItems().add(oi);
            subtotal = subtotal.add(oi.getLineTotal());
        }
        subtotal = Money.of(subtotal);

        BigDecimal discount = Money.of("0");
        if (req.couponCode() != null && !req.couponCode().isBlank()) {
            Coupon coupon = couponService.checkUsable(req.couponCode(), subtotal);
            discount = couponService.calculateDiscount(coupon, subtotal);
            coupon.setUsedCount(coupon.getUsedCount() + 1);
            order.setCoupon(coupon);
        }
        BigDecimal afterDiscount = subtotal.subtract(discount);
        BigDecimal shipping = afterDiscount.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 ? Money.of("0") : SHIPPING_FEE;

        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setShippingFee(shipping);
        order.setTotal(Money.of(afterDiscount.add(shipping)));

        for (CartItem ci : cart.getItems()) ci.getProduct().setStock(ci.getProduct().getStock() - ci.getQuantity());
        cart.getItems().clear();
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(User user, boolean all) {
        if (all && user.getRole() != Role.ADMIN) throw new ForbiddenException("Only admins can list all orders");
        List<Order> orders = all ? orderRepository.findAllByOrderByCreatedAtDescIdDesc()
                : orderRepository.findByUserIdOrderByCreatedAtDescIdDesc(user.getId());
        return orders.stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(User user, Long id) {
        return OrderResponse.from(findAccessible(user, id));
    }

    /** Customer cancellation: only PENDING or CONFIRMED orders; stock is returned. */
    @Transactional
    public OrderResponse cancel(User user, Long id) {
        Order order = findAccessible(user, id);
        changeStatus(order, OrderStatus.CANCELLED);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus next) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id " + id));
        changeStatus(order, next);
        return OrderResponse.from(order);
    }

    private void changeStatus(Order order, OrderStatus next) {
        if (!order.getStatus().canMoveTo(next))
            throw new ConflictException("Cannot change order status from " + order.getStatus() + " to " + next);
        if (next == OrderStatus.CANCELLED)
            order.getItems().forEach(i -> i.getProduct().setStock(i.getProduct().getStock() + i.getQuantity()));
        order.setStatus(next);
    }

    private Order findAccessible(User user, Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id " + id));
        if (user.getRole() != Role.ADMIN && !order.getUser().getId().equals(user.getId()))
            throw new ForbiddenException("You do not have access to this order");
        return order;
    }

    private String generateOrderNumber() {
        return "ORD-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + String.format("%05d", ThreadLocalRandom.current().nextInt(100000));
    }
}
