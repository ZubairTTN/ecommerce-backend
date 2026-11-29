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

    @Operation(summary = "Verify login credentials")
    @PostMapping("/login")
    public ResponseEntity<ApiResponseDTO> login(@Valid @RequestBody LoginRequestDTO request)
    {
        ApiResponseDTO response = authService.login(request);

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }
}
