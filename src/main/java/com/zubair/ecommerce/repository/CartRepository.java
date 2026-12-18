package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Cart;
import com.zubair.ecommerce.entity.CartId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("""
    SELECT cart
    FROM Cart cart
    WHERE cart.customerUser.id = :userId
      AND cart.wishlistItem = false
    ORDER BY cart.id.productVariationId ASC
    """)
    List<Cart> findItemsForCheckout(
            @Param("userId") UUID userId
    );

    @EntityGraph(attributePaths = {
            "productVariation",
            "productVariation.product"
    })
    List<Cart> findByCustomerUser_IdAndWishlistItemTrueOrderById_ProductVariationIdAsc(
            UUID userId
    );
}