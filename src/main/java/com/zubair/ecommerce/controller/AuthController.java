package com.zubair.ecommerce.controller;


import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.zubair.ecommerce.service.impl.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Regsiter new customer")
    @PostMapping("/register/customer")
    public ResponseEntity<ApiResponseDTO> registerCustomer(@Valid @RequestBody RegisterRequestDTO request)
    {
        ApiResponseDTO response = authService.register(request);

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "Activate user account using activation token")
    @PutMapping("/activate")
    public ResponseEntity<ApiResponseDTO> activateAccount(@RequestParam String token)
    {
        ApiResponseDTO response = authService.activateAccount(token);

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "Resend Activation Link")
    @PostMapping("/resend-activation")
    public ResponseEntity<ApiResponseDTO> resendActivation(@Valid @RequestBody ResendActivationRequestDTO request)
    {
        ApiResponseDTO response = authService.resendActivationLink(request.getEmail());

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "Register a seller")
    @PostMapping("/register/seller")
    public ResponseEntity<ApiResponseDTO> registerSeller(@Valid @RequestBody SellerRegisterRequestDTO request)
    {
        ApiResponseDTO response = authService.registerSeller(request);

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "Login and obtain an access token")
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO request) {

        return ResponseEntity.ok(authService.login(request));
    }

    @Operation(summary = "Get the current authenticated account")
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> currentAccount(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        /* @AuthenticationPrincipal is a Spring Security annotation that automatically retrieves the principal of the currently authenticated user and injects it into the controller method. */
        return ResponseEntity.ok(Map.of(
                "userId", userDetails.getUserId(),
                "email", userDetails.getUsername(),
                "role", userDetails.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        ));
    }

    @Operation(summary = "Rotate refresh token and obtain new tokens")
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponseDTO> refresh(
            @Valid @RequestBody RefreshTokenRequestDTO request) {

        return ResponseEntity.ok(
                authService.refresh(request.getRefreshToken())
        );
    }

    @Operation(summary = "Log out the current token pair")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponseDTO> logout(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody RefreshTokenRequestDTO request) {

        String accessToken = authorization.substring(7);

        return ResponseEntity.ok(
                authService.logout(
                        userDetails.getUserId(),
                        accessToken,
                        request.getRefreshToken()
                )
        );
    }

    @Operation(summary = "Request a password reset token")
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponseDTO> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequestDTO request) {

        ApiResponseDTO response =
                authService.requestPasswordReset(request.getEmail());

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "Reset password using an emailed token")
    @PutMapping("/reset-password")
    public ResponseEntity<ApiResponseDTO> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDTO request) {

        ApiResponseDTO response = authService.resetPassword(request);

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "Change my password")
    @PutMapping("/change-password")
    public ResponseEntity<ApiResponseDTO> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequestDTO request
    ) {
        return ResponseEntity.ok(
                authService.changePassword(
                        userDetails.getUserId(),
                        request
                )
        );
    }
}
