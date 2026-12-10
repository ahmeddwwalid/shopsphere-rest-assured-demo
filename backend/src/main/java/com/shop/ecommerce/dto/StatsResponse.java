package com.shop.ecommerce.dto;

import java.math.BigDecimal;
import java.util.Map;

public record StatsResponse(long totalProducts, long lowStockProducts, long totalUsers, long totalOrders,
                            BigDecimal totalRevenue, Map<String, Long> ordersByStatus) {}
