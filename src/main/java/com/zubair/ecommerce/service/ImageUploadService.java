package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ImageUploadService {

    ApiResponseDTO uploadProfileImage(UUID userId, MultipartFile file);

    Resource getProfileImage(UUID userId); /* Resource represents content that the controller can send back as a file response. */

    String storeVariationImage(
            UUID productId,
            UUID variationId,
            MultipartFile file,
            boolean primary
    );

    void deleteVariationImages(UUID productId, UUID variationId);

    void deleteVariationImage(
            UUID productId,
            UUID variationId,
            String filename
    );

    Resource getVariationImage(
            UUID productId,
            UUID variationId,
            String filename
    );

    List<String> getSecondaryImageNames(
            UUID productId,
            UUID variationId
    );

}