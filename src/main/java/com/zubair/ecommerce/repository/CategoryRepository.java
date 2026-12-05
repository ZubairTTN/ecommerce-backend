package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CategoryRepository
        extends JpaRepository<Category, UUID> {

    boolean existsByNameIgnoreCase(String name);

    Page<Category> findByNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );

    Page<Category> findByParentCategory_IdAndNameContainingIgnoreCase(
            UUID parentId,
            String name,
            Pageable pageable
    );
}