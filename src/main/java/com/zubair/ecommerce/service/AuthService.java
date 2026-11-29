package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.LoginRequestDTO;
import com.zubair.ecommerce.dto.RegisterRequestDTO;
import com.zubair.ecommerce.dto.SellerRegisterRequestDTO;

/* Input — RegisterRequestDTO:
* Output — ApiResponseDTO: */

public interface AuthService {

    ApiResponseDTO register(RegisterRequestDTO request);
    ApiResponseDTO activateAccount(String token);
    ApiResponseDTO resendActivationLink(String email);
    ApiResponseDTO registerSeller(SellerRegisterRequestDTO request);
    ApiResponseDTO login(LoginRequestDTO request);
}
