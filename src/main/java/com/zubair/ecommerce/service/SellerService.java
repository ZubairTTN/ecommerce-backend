package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;

import java.util.List;
import java.util.UUID;

public interface SellerService {

    SellerResponseDTO getProfile(UUID userId);

    SellerResponseDTO updateProfile(
            UUID userId,
            UpdateSellerProfileRequestDTO request
    );

    ApiResponseDTO updateAddress(
            UUID userId,
            UpdateSellerAddressRequestDTO request
    );

    List<CategoryDetailsResponseDTO> getCategories();

}