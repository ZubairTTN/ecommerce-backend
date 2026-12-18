package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.ProductVariations;
import com.zubair.ecommerce.repository.projection.PriceRangeProjection;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ProductVariationsRepository
        extends JpaRepository<ProductVariations, UUID> {

    Optional<ProductVariations> findFirstByProduct_IdOrderByIdAsc(
            UUID productId
    );

    Optional<ProductVariations> findByIdAndProduct_Id(
            UUID variationId,
            UUID productId
    );

    Page<ProductVariations> findByProduct_Id(
            UUID productId,
            Pageable pageable
    );

    List<ProductVariations> findByProduct_IdOrderByIdAsc(UUID productId);

    List<ProductVariations> findByProduct_IdAndIsActiveTrueOrderByIdAsc(
            UUID productId
    );

    Optional<ProductVariations> findFirstByProduct_IdAndIsActiveTrue(
            UUID productId
    );

    @Query("""
    SELECT MIN(variation.price) AS minPrice,
           MAX(variation.price) AS maxPrice
    FROM ProductVariations variation
    JOIN variation.product product
    WHERE variation.isActive = true
      AND product.isActive = true
      AND product.isDeleted = false
      AND product.category.id IN :categoryIds
    """)
    PriceRangeProjection findAvailablePriceRange(
            @Param("categoryIds") Set<UUID> categoryIds
    );


    /* Suppose stock is 5 and two customers each try to buy 4.
Without coordination, both requests could read 5 and both accept the purchase.
With the lock:
1. Customer A locks the variation and reads stock 5.
2. Customer B’s locking request waits.
3. A deducts 4 and commits, leaving stock 1.
4. B acquires the lock and reads stock 1.
5. B’s request is rejected because 4 units are no longer available.
The lock does not check or deduct stock itself. Our service will do those operations while holding it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT variation
    FROM ProductVariations variation
    WHERE variation.id = :variationId
    """)
    Optional<ProductVariations> findByIdForUpdate(
            @Param("variationId") UUID variationId
    );


    Optional<ProductVariations> findByIdAndProduct_IdAndIsActiveTrue(
            UUID variationId,
            UUID productId
    );
}