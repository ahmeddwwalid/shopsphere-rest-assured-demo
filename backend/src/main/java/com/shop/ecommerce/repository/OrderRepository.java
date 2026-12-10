package com.shop.ecommerce.repository;

import com.shop.ecommerce.entity.Order;
import com.shop.ecommerce.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);
    List<Order> findAllByOrderByCreatedAtDescIdDesc();
    long countByStatus(OrderStatus status);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.status <> com.shop.ecommerce.entity.OrderStatus.CANCELLED")
    BigDecimal totalRevenue();
}
