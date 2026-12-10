package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.PageResponse;
import com.shop.ecommerce.dto.ProductRequest;
import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CartItemRepository;
import com.shop.ecommerce.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;

    public ProductService(ProductRepository productRepository, CartItemRepository cartItemRepository) {
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String search, String category, BigDecimal minPrice, BigDecimal maxPrice,
                                                Boolean inStock, String sort, int page, int size) {
        if (page < 0) throw new BadRequestException("Page must be 0 or greater");
        if (size < 1 || size > 100) throw new BadRequestException("Size must be between 1 and 100");
        if (minPrice != null && minPrice.signum() < 0) throw new BadRequestException("minPrice cannot be negative");
        if (maxPrice != null && maxPrice.signum() < 0) throw new BadRequestException("maxPrice cannot be negative");
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0)
            throw new BadRequestException("minPrice cannot be greater than maxPrice");

        Specification<Product> spec = (root, q, cb) -> cb.isTrue(root.get("active"));
        if (search != null && !search.isBlank()) {
            String like = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("description")), like),
                    cb.like(cb.lower(root.get("category")), like)));
        }
        if (category != null && !category.isBlank())
            spec = spec.and((root, q, cb) -> cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase()));
        if (minPrice != null) spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice));
        if (maxPrice != null) spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice));
        if (Boolean.TRUE.equals(inStock)) spec = spec.and((root, q, cb) -> cb.greaterThan(root.get("stock"), 0));

        return PageResponse.from(productRepository.findAll(spec, PageRequest.of(page, size, toSort(sort)))
                .map(ProductResponse::from));
    }

    private Sort toSort(String sort) {
        if (sort == null || sort.isBlank()) return Sort.by("id");
        return switch (sort) {
            case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id"));
            case "price_desc" -> Sort.by("price").descending().and(Sort.by("id"));
            case "name" -> Sort.by("name").ascending();
            case "rating" -> Sort.by("rating").descending().and(Sort.by("id"));
            case "newest" -> Sort.by("createdAt").descending().and(Sort.by("id").descending());
            default -> throw new BadRequestException(
                    "Invalid sort value. Allowed: price_asc, price_desc, name, rating, newest");
        };
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<String> categories() {
        return productRepository.findActiveCategories();
    }

    @Transactional
    public ProductResponse create(ProductRequest req) {
        Product p = new Product();
        apply(p, req);
        return ProductResponse.from(productRepository.save(p));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest req) {
        Product p = findActive(id);
        apply(p, req);
        return ProductResponse.from(p);
    }

    /** Soft delete: product leaves the catalog and all carts, but past orders keep referencing it. */
    @Transactional
    public void delete(Long id) {
        Product p = findActive(id);
        p.setActive(false);
        cartItemRepository.deleteByProductId(id);
    }

    Product findActive(Long id) {
        return productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    private void apply(Product p, ProductRequest req) {
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setPrice(Money.of(req.price()));
        p.setStock(req.stock());
        p.setCategory(req.category().trim());
        p.setImageUrl(req.imageUrl());
        if (req.rating() != null) p.setRating(req.rating());
    }
}
