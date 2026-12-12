package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.ProductVariations;
import com.zubair.ecommerce.repository.projection.PriceRangeProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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
}