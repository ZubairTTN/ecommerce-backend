package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Orders;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import java.util.UUID;

public interface OrdersRepository
        extends JpaRepository<Orders, UUID> {

    @EntityGraph(attributePaths = {
            "orderProducts",
            "orderProducts.productVariation",
            "orderProducts.productVariation.product"
    })
    Optional<Orders> findByIdAndCustomerUser_Id(
            UUID orderId,
            UUID userId
    );

    Page<Orders> findByCustomerUser_Id(
            UUID userId,
            Pageable pageable
    );


    /* If the filter is absent, the query returns orders from all customers. Otherwise, it restricts results to that customer. */
    @EntityGraph(attributePaths = "customerUser")
    @Query("""
    SELECT purchase
    FROM Orders purchase
    WHERE :customerUserId IS NULL
       OR purchase.customerUser.id = :customerUserId
    """)
    Page<Orders> findOrdersForAdmin(
            @Param("customerUserId") UUID customerUserId,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT purchase
        FROM Orders purchase
        WHERE purchase.id = :orderId
        """)
    Optional<Orders> findByIdForUpdate(
            @Param("orderId") UUID orderId
    );
}