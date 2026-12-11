package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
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

    Optional<Product> findByIdAndIsDeletedFalse(UUID productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT product
        FROM Product product
        WHERE product.id = :productId
          AND product.isDeleted = false
        """)
    Optional<Product> findUndeletedByIdForUpdate(
            @Param("productId") UUID productId
    );

    Page<Product> findBySeller_User_IdAndIsDeletedFalseAndNameContainingIgnoreCase(
            UUID userId,
            String name,
            Pageable pageable
    );

    boolean existsByNameIgnoreCaseAndBrandIgnoreCaseAndCategory_IdAndSeller_IdAndIdNotAndIsDeletedFalse(
            String name,
            String brand,
            UUID categoryId,
            UUID sellerId,
            UUID productId
    );
}