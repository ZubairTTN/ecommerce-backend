package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ProductService {

    ApiResponseDTO createProduct(
            UUID userId,
            ProductRequestDTO request
    );

    ApiResponseDTO activateProduct(UUID productId);

    ApiResponseDTO deactivateProduct(UUID productId);

    ApiResponseDTO createVariation(
            UUID userId,
            UUID productId,
            ProductVariationRequestDTO request,
            MultipartFile primaryImage,
            List<MultipartFile> secondaryImages
    );

    ProductResponseDTO getProduct(UUID userId, UUID productId);

    ProductVariationResponseDTO getVariation(
            UUID userId,
            UUID productId,
            UUID variationId
    );

    Page<ProductResponseDTO> getProducts(
            UUID userId,
            int pageNumber,
            int pageSize,
            String name,
            String sort,
            String order
    );

    Page<ProductVariationResponseDTO> getVariations(
            UUID userId,
            UUID productId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    );

    ApiResponseDTO deleteProduct(UUID userId, UUID productId);
    ApiResponseDTO updateProduct(
            UUID userId,
            UUID productId,
            UpdateProductRequestDTO request
    );

    ApiResponseDTO updateVariation(
            UUID userId,
            UUID productId,
            UUID variationId,
            UpdateProductVariationRequestDTO request
    );

    ApiResponseDTO replaceVariationPrimaryImage(
            UUID userId,
            UUID productId,
            UUID variationId,
            MultipartFile primaryImage
    );

    Resource getVariationPrimaryImage(
            UUID userId,
            UUID productId,
            UUID variationId
    );

    AdminProductResponseDTO getProductForAdmin(UUID productId);
}