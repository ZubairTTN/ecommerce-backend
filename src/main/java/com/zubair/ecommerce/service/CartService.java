package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.AddToCartRequestDTO;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.CartResponseDTO;
import com.zubair.ecommerce.dto.UpdateCartQuantityRequestDTO;

import java.util.UUID;

public interface CartService {

    ApiResponseDTO addToCart(
            UUID userId,
            AddToCartRequestDTO request
    );

    CartResponseDTO getCart(UUID userId);

    ApiResponseDTO updateQuantity(
            UUID userId,
            UUID variationId,
            UpdateCartQuantityRequestDTO request
    );

    ApiResponseDTO removeItem(UUID userId, UUID variationId);

    ApiResponseDTO emptyCart(UUID userId);
}