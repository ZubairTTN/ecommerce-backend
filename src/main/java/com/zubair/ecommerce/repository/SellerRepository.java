package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Seller;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

public interface SellerRepository extends JpaRepository<Seller, UUID> {
    Optional<Seller> findByUserId(UUID userId);

    boolean existsByGstIgnoreCase(String gst);

    boolean existsByCompanyNameIgnoreCase(String companyName);

    Page<Seller>
    findByUser_EmailContainingIgnoreCaseAndIsDeletedFalseAndUser_IsDeletedFalse(
            String email,
            Pageable pageable);

    boolean existsByCompanyNameIgnoreCaseAndIdNot(
            String companyName,
            UUID sellerId
    );

}
