package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.ProductReviewRequestDTO;
import com.zubair.ecommerce.dto.ProductReviewResponseDTO;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface ProductReviewService {

    ApiResponseDTO addReview(
            UUID userId,
            UUID productId,
            ProductReviewRequestDTO request
    );

    Page<ProductReviewResponseDTO> getReviews(
            UUID productId,
            int pageNumber,
            int pageSize
    );
}