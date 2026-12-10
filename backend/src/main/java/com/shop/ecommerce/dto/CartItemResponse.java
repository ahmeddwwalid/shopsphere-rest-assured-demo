package com.shop.ecommerce.dto;

import java.math.BigDecimal;

public record CartItemResponse(Long id, Long productId, String productName, String imageUrl, BigDecimal unitPrice,
                               Integer quantity, BigDecimal lineTotal, Integer availableStock) {}
