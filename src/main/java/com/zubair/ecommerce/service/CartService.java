package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;

import java.util.List;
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

    ApiResponseDTO addToWishlist(
            UUID userId,
            UUID variationId
    );

    List<WishlistItemResponseDTO> getWishlist(UUID userId);

    ApiResponseDTO removeWishlistItem(
            UUID userId,
            UUID variationId
    );
}