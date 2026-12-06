package com.zubair.ecommerce.service;
import com.zubair.ecommerce.dto.*;

import java.util.List;
import java.util.UUID;


public interface CustomerService {

    CustomerResponseDTO getProfile(UUID userId);
    CustomerResponseDTO updateProfile(
            UUID userId,
            UpdateCustomerProfileRequestDTO request
    );

    ApiResponseDTO addAddress(UUID userId, AddressDTO request);
    List<AddressResponseDTO> getAddresses(UUID userId);

    ApiResponseDTO updateAddress(
            UUID userId,
            UUID addressId,
            AddressDTO request
    );

    ApiResponseDTO deleteAddress(UUID userId, UUID addressId);

    List<CategoryResponseDTO> getCategories(UUID categoryId);
}