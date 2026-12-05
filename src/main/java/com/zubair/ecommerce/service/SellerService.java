package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.SellerResponseDTO;
import com.zubair.ecommerce.dto.UpdateSellerProfileRequestDTO;
import com.zubair.ecommerce.dto.AddressDTO;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import java.util.UUID;

public interface SellerService {

    SellerResponseDTO getProfile(UUID userId);

    SellerResponseDTO updateProfile(
            UUID userId,
            UpdateSellerProfileRequestDTO request
    );

    ApiResponseDTO updateAddress(UUID userId, AddressDTO request);

}