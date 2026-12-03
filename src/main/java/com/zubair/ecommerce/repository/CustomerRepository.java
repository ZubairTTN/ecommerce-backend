package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByUserId(UUID userId);

    Page<Customer>findByUser_EmailContainingIgnoreCaseAndIsDeletedFalseAndUser_IsDeletedFalse(
            String email,
            Pageable pageable);
}
