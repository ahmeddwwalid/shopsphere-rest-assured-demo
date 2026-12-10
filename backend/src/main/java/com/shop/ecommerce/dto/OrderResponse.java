package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Order;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Long id, String orderNumber, String status, String paymentMethod, String shippingAddress,
                            List<OrderItemResponse> items, BigDecimal subtotal, BigDecimal discount,
                            BigDecimal shippingFee, BigDecimal total, String couponCode, String customerEmail,
                            String customerName, List<String> allowedNextStatuses, LocalDateTime createdAt) {
    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getOrderNumber(), o.getStatus().name(), o.getPaymentMethod().name(),
                o.getShippingAddress(),
                o.getItems().stream().map(i -> new OrderItemResponse(i.getProduct().getId(), i.getProductName(),
                        i.getProduct().getImageUrl(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal())).toList(),
                o.getSubtotal(), o.getDiscount(), o.getShippingFee(), o.getTotal(),
                o.getCoupon() == null ? null : o.getCoupon().getCode(),
                o.getUser().getEmail(), o.getUser().getFullName(),
                o.getStatus().allowedNext().stream().map(Enum::name).sorted().toList(),
                o.getCreatedAt());
    }
}
