package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository
        extends JpaRepository<Category, UUID> {

    Optional<Category> findByIdAndIsDeletedFalse(UUID id);

    boolean existsByIdAndIsDeletedFalse(UUID id);

    boolean existsByNameIgnoreCaseAndIsDeletedFalse(String name);

    boolean existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse(
            String name,
            UUID categoryId
    );

    boolean existsByParentCategory_IdAndIsDeletedFalse(UUID parentId);

    Page<Category> findByNameContainingIgnoreCaseAndIsDeletedFalse(
            String name,
            Pageable pageable
    );

    Page<Category>
    findByParentCategory_IdAndNameContainingIgnoreCaseAndIsDeletedFalse(
            UUID parentId,
            String name,
            Pageable pageable
    );

    /* It selects a category when both of the following conditions are satisfied:
1. The category itself must have isDeleted = false.
2. The category must either have no immediate children, or all its immediate children must have isDeleted = true. */
    @Query("""
        SELECT category
        FROM Category category
        WHERE category.isDeleted = false
          AND NOT EXISTS (
              SELECT child.id
              FROM Category child
              WHERE child.parentCategory = category
                AND child.isDeleted = false
          )
        ORDER BY category.name ASC, category.id ASC
        """)
    List<Category> findUndeletedLeafCategories();

    /* Fetches all top-level (root) categories (like Electronics, Fashion) */
    List<Category> findByParentCategoryIsNullAndIsDeletedFalseOrderByNameAscIdAsc();

    /* return its immediate children. */
    List<Category> findByParentCategory_IdAndIsDeletedFalseOrderByNameAscIdAsc(
            UUID parentId
    );

    List<Category> findByParentCategory_IdInAndIsDeletedFalse(
            List<UUID> parentIds
    );


}