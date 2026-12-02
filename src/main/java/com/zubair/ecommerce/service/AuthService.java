package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;

/* Input — RegisterRequestDTO:
* Output — ApiResponseDTO: */

public interface AuthService {

    ApiResponseDTO register(RegisterRequestDTO request);
    ApiResponseDTO activateAccount(String token);
    ApiResponseDTO resendActivationLink(String email);
    ApiResponseDTO registerSeller(SellerRegisterRequestDTO request);
    LoginResponseDTO login(LoginRequestDTO request);

}
