package com.shop.ecommerce.dto;

import com.shop.ecommerce.entity.Product;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(Long id, String name, String description, BigDecimal price, Integer stock,
                              boolean inStock, String category, String imageUrl, Double rating, LocalDateTime createdAt) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getStock(),
                p.getStock() > 0, p.getCategory(), p.getImageUrl(), p.getRating(), p.getCreatedAt());
    }
}
