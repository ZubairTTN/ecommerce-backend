package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.OrderProduct;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.zubair.ecommerce.dto.PendingOrderReminderDTO;
import com.zubair.ecommerce.enums.OrderStatusType;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderProductRepository
        extends JpaRepository<OrderProduct, UUID> {

    @EntityGraph(attributePaths = {
            "order",
            "productVariation",
            "productVariation.product"
    })
    Page<OrderProduct> findByProductVariation_Product_Seller_User_Id(
            UUID userId,
            Pageable pageable
    );
    /* OrderProduct → ProductVariation → Product → Seller → User ID */


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT item
    FROM OrderProduct item
    WHERE item.id = :itemId
    """)
    Optional<OrderProduct> findByIdForUpdate(
            @Param("itemId") UUID itemId
    );

    @Transactional(readOnly = true)
    @Query("""
    SELECT new com.zubair.ecommerce.dto.PendingOrderReminderDTO(
        seller.id,
        sellerUser.email,
        purchase.id,
        item.id,
        product.name,
        item.quantity
    )
    FROM OrderProduct item
    JOIN item.order purchase
    JOIN item.productVariation variation
    JOIN variation.product product
    JOIN product.seller seller
    JOIN seller.user sellerUser
    WHERE item.currentStatus = :status
    ORDER BY seller.id, purchase.id, item.id
    """)
    List<PendingOrderReminderDTO> findItemsForSellerReminder(
            @Param("status") OrderStatusType status
    );
}