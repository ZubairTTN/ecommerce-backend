package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.ProductVariations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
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
}