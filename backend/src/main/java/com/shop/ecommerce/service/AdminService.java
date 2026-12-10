package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.StatsResponse;
import com.shop.ecommerce.entity.OrderStatus;
import com.shop.ecommerce.repository.OrderRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminService {
    public static final int LOW_STOCK_THRESHOLD = 5;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminService(ProductRepository productRepository, UserRepository userRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) byStatus.put(s.name(), orderRepository.countByStatus(s));
        return new StatsResponse(productRepository.countByActiveTrue(),
                productRepository.countByActiveTrueAndStockLessThan(LOW_STOCK_THRESHOLD),
                userRepository.count(), orderRepository.count(), Money.of(orderRepository.totalRevenue()), byStatus);
    }
}
