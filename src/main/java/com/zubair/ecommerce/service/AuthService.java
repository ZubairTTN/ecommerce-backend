package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;

import java.util.UUID;

/* Input — RegisterRequestDTO:
* Output — ApiResponseDTO: */

public interface AuthService {

    ApiResponseDTO register(RegisterRequestDTO request);
    ApiResponseDTO activateAccount(String token);
    ApiResponseDTO resendActivationLink(String email);
    ApiResponseDTO registerSeller(SellerRegisterRequestDTO request);
    LoginResponseDTO login(LoginRequestDTO request);
    LoginResponseDTO refresh(String refreshToken);
    ApiResponseDTO logout(
            UUID userId,
            String accessToken,
            String refreshToken);
    ApiResponseDTO requestPasswordReset(String email);
    ApiResponseDTO resetPassword(ResetPasswordRequestDTO request);

    ApiResponseDTO changePassword(
            UUID userId,
            ChangePasswordRequestDTO request
    );

}
