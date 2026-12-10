package com.shop.ecommerce.repository;

import com.shop.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    Optional<Product> findByIdAndActiveTrue(Long id);
    long countByActiveTrue();
    long countByActiveTrueAndStockLessThan(int stock);

    @Query("select distinct p.category from Product p where p.active = true order by p.category")
    List<String> findActiveCategories();
}
