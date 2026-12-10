package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "2. Products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) { this.productService = productService; }

    @GetMapping
    @Operation(summary = "List products with search, filters, sorting and paging (public)")
    public PageResponse<ProductResponse> list(@RequestParam(required = false) String search,
                                              @RequestParam(required = false) String category,
                                              @RequestParam(required = false) BigDecimal minPrice,
                                              @RequestParam(required = false) BigDecimal maxPrice,
                                              @RequestParam(required = false) Boolean inStock,
                                              @RequestParam(required = false) String sort,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "12") int size) {
        return productService.search(search, category, minPrice, maxPrice, inStock, sort, page, size);
    }

    @GetMapping("/categories")
    @Operation(summary = "List all product categories (public)")
    public List<String> categories() {
        return productService.categories();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one product (200, 404)")
    public ProductResponse get(@PathVariable Long id) {
        return productService.get(id);
    }

    @PostMapping
    @Operation(summary = "Create a product - ADMIN (201, 400, 401, 403)")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(req));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product - ADMIN (200, 400, 401, 403, 404)")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return productService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product - ADMIN (200, 401, 403, 404)")
    public MessageResponse delete(@PathVariable Long id) {
        productService.delete(id);
        return new MessageResponse("Product " + id + " deleted successfully");
    }
}
