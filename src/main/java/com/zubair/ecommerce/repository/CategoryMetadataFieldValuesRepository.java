package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.CategoryMetadataFieldValues;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CategoryMetadataFieldValuesRepository
        extends JpaRepository<CategoryMetadataFieldValues, UUID> {

    boolean existsByCategory_IdAndMetadataField_IdAndValueIgnoreCase(
            UUID categoryId,
            UUID metadataFieldId,
            String value
    );

    /* @EntityGraph tells JPA to fetch the associated metadataField alongside those records. We need the field’s ID and name when building the response, so this avoids loading each field separately. */
    @EntityGraph(attributePaths = "metadataField")
    List<CategoryMetadataFieldValues> findAllByCategory_Id(
            UUID categoryId,
            Sort sort
    );

    boolean existsByCategory_IdAndMetadataField_Id(
            UUID categoryId,
            UUID metadataFieldId
    );
}