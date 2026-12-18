package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByUserId(UUID userId);

    Page<Customer>findByUser_EmailContainingIgnoreCaseAndIsDeletedFalseAndUser_IsDeletedFalse(
            String email,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT customer
    FROM Customer customer
    WHERE customer.user.id = :userId
    """)
    Optional<Customer> findByUserIdForUpdate(
            @Param("userId") UUID userId
    );
}
