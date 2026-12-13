package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.ProductReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductReviewRepository
        extends JpaRepository<ProductReview, UUID> {

    boolean existsByCustomer_IdAndProduct_Id(
            UUID customerId,
            UUID productId
    );

    @EntityGraph(attributePaths = {
            "customer",
            "customer.user"
    })
    Page<ProductReview> findByProduct_Id(
            UUID productId,
            Pageable pageable
    );
}