package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.CategoryMetadataField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface CategoryMetadataFieldRepository
        extends JpaRepository<CategoryMetadataField, UUID> {

    boolean existsByNameIgnoreCase(String name);

    Page<CategoryMetadataField> findByNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );

    Optional<CategoryMetadataField> findByNameIgnoreCase(String name);


}