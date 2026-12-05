package com.zubair.ecommerce.service;
import com.zubair.ecommerce.dto.UpdateCustomerProfileRequestDTO;
import com.zubair.ecommerce.dto.CustomerResponseDTO;
import com.zubair.ecommerce.dto.AddressDTO;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.AddressResponseDTO;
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
}