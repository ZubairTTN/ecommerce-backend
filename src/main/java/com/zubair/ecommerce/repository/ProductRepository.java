package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductRepository
        extends JpaRepository<Product, UUID> {

    boolean existsByCategory_IdAndIsDeletedFalse(UUID categoryId);

    /* checks whether a product already exists in the database with the same name, brand, category and seller, and has not been soft-deleted. */
    boolean existsByNameIgnoreCaseAndBrandIgnoreCaseAndCategory_IdAndSeller_IdAndIsDeletedFalse(
            String name,
            String brand,
            UUID categoryId,
            UUID sellerId
    );
}