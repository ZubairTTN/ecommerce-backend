package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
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

    @Query("""
    SELECT product
    FROM Product product
    WHERE product.isDeleted = false
      AND product.isActive = true
      AND LOWER(product.name) LIKE
          LOWER(CONCAT('%', :name, '%'))
      AND (:categoryId IS NULL OR product.category.id = :categoryId)
      AND (:sellerId IS NULL OR product.seller.id = :sellerId)
    """)
    Page<Product> findProductsForAdmin(
            @Param("name") String name,
            @Param("categoryId") UUID categoryId,
            @Param("sellerId") UUID sellerId,
            Pageable pageable
    );

    Optional<Product> findByIdAndIsDeletedFalseAndIsActiveTrue(
            UUID productId
    );

    @Query("""
    SELECT product
    FROM Product product
    WHERE product.isDeleted = false
      AND product.isActive = true
      AND product.category.id IN :categoryIds
      AND LOWER(product.name) LIKE
          LOWER(CONCAT('%', :name, '%'))
      AND EXISTS (
          SELECT variation.id
          FROM ProductVariations variation
          WHERE variation.product = product
            AND variation.isActive = true
      )
    """)
    Page<Product> findProductsForCustomer(
            @Param("categoryIds") Set<UUID> categoryIds,
            @Param("name") String name,
            Pageable pageable
    );

    @Query("""
    SELECT product
    FROM Product product
    WHERE product.isDeleted = false
      AND product.isActive = true
      AND product.category.id = :categoryId
      AND product.id <> :productId
      AND LOWER(product.name) LIKE
          LOWER(CONCAT('%', :name, '%'))
      AND EXISTS (
          SELECT variation.id
          FROM ProductVariations variation
          WHERE variation.product = product
            AND variation.isActive = true
      )
    """)
    Page<Product> findSimilarProducts(
            @Param("categoryId") UUID categoryId,
            @Param("productId") UUID productId,
            @Param("name") String name,
            Pageable pageable
    );

    @Query("""
    SELECT DISTINCT product.brand
    FROM Product product
    WHERE product.isDeleted = false
      AND product.isActive = true
      AND product.category.id IN :categoryIds
      AND EXISTS (
          SELECT variation.id
          FROM ProductVariations variation
          WHERE variation.product = product
            AND variation.isActive = true
      )
    ORDER BY product.brand ASC
    """)
    List<String> findAvailableBrands(
            @Param("categoryIds") Set<UUID> categoryIds
    );
}