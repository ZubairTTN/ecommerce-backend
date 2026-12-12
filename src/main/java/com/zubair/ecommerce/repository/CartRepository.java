package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Cart;
import com.zubair.ecommerce.entity.CartId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CartRepository extends JpaRepository<Cart, CartId> {

    @EntityGraph(attributePaths = {
            "productVariation",
            "productVariation.product"
    })
    List<Cart> findByCustomerUser_IdAndWishlistItemFalseOrderById_ProductVariationIdAsc(
            UUID userId
    );

    long deleteByCustomerUser_IdAndWishlistItemFalse(UUID userId);
}