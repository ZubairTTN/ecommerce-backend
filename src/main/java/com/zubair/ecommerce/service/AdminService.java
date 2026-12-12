package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;


public interface AdminService {

    Page<CustomerResponseDTO> getAllCustomers(
            int pageNumber,
            int pageSize,
            String email,
            String sort,
            String order);

    Page<SellerResponseDTO> getAllSellers(
            int pageNumber,
            int pageSize,
            String email,
            String sort,
            String order);

    ApiResponseDTO activateUser(UUID userId);

    ApiResponseDTO deactivateUser(UUID userId);

    ApiResponseDTO addMetadataField(String name);

    Page<MetadataFieldResponseDTO> getMetadataFields(
            int pageNumber,
            int pageSize,
            String name,
            String sort,
            String order
    );

    CategoryResponseDTO addCategory(String name, UUID parentId);

    Page<CategoryResponseDTO> getCategories(
            int pageNumber,
            int pageSize,
            String name,
            UUID parentId,
            String sort,
            String order
    );

    CategoryDetailsResponseDTO getCategory(UUID categoryId);

    CategoryResponseDTO updateCategory(
            UUID categoryId,
            String name
    );

    ApiResponseDTO addCategoryMetadataValues(
            UUID categoryId,
            UUID metadataFieldId,
            List<String> values
    );

    List<CategoryMetadataValuesResponseDTO> getCategoryMetadataValues(
            UUID categoryId
    );

    ApiResponseDTO deleteCategory(UUID categoryId);

    ApiResponseDTO updateCategoryMetadataValues(
            UUID categoryId,
            UUID metadataFieldId,
            List<String> values
    );


}