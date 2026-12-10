package com.shop.ecommerce.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Order life-cycle (state machine):
 * PENDING -> CONFIRMED -> SHIPPED -> DELIVERED
 * PENDING / CONFIRMED -> CANCELLED
 * DELIVERED and CANCELLED are final states.
 */
public enum OrderStatus {
    PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED;

    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(SHIPPED, CANCELLED);
            case SHIPPED -> EnumSet.of(DELIVERED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canMoveTo(OrderStatus next) {
        return allowedNext().contains(next);
    }
}
