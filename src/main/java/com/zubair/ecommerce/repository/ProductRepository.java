package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductRepository
        extends JpaRepository<Product, UUID> {

    boolean existsByCategory_IdAndIsDeletedFalse(UUID categoryId);
}