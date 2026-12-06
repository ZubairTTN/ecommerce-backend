package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.ProductRequestDTO;

import java.util.UUID;

public interface ProductService {

    ApiResponseDTO createProduct(
            UUID userId,
            ProductRequestDTO request
    );
}