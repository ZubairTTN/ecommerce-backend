package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.CustomerResponseDTO;
import com.zubair.ecommerce.dto.SellerResponseDTO;
import org.springframework.data.domain.Page;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import java.util.UUID;
public interface AdminService {

    Page<CustomerResponseDTO> getAllCustomers(
            int pageNumber,
            int pageSize,
            String email,
            String sort,
            String order);

    Page<SellerResponseDTO> getAllSellers(
            int pageNumber,
            int pageSize,
            String email,
            String sort,
            String order);

    ApiResponseDTO activateUser(UUID userId);

    ApiResponseDTO deactivateUser(UUID userId);


}