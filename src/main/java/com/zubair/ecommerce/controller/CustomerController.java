package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.CustomerResponseDTO;
import com.zubair.ecommerce.service.CustomerService;
import com.zubair.ecommerce.service.impl.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.zubair.ecommerce.dto.UpdateCustomerProfileRequestDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.zubair.ecommerce.dto.AddressDTO;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import com.zubair.ecommerce.dto.AddressResponseDTO;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @Operation(summary = "View my customer profile")
    @GetMapping("/profile")
    public ResponseEntity<CustomerResponseDTO> getProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(
                customerService.getProfile(userDetails.getUserId())
        );
    }

    @Operation(summary = "Update my customer profile")
    @PatchMapping("/profile")
    public ResponseEntity<CustomerResponseDTO> updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateCustomerProfileRequestDTO request
    ) {
        return ResponseEntity.ok(
                customerService.updateProfile(
                        userDetails.getUserId(),
                        request
                )
        );
    }

    @Operation(summary = "Add my address")
    @PostMapping("/addresses")
    public ResponseEntity<ApiResponseDTO> addAddress(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AddressDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        customerService.addAddress(
                                userDetails.getUserId(),
                                request
                        )
                );
    }

    @Operation(summary = "View my addresses")
    @GetMapping("/addresses")
    public ResponseEntity<List<AddressResponseDTO>> getAddresses(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                customerService.getAddresses(userDetails.getUserId())
        );
    }

    @Operation(summary = "Update my address")
    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponseDTO> updateAddress(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("addressId") UUID addressId,
            @Valid @RequestBody AddressDTO request
    ) {
        return ResponseEntity.ok(
                customerService.updateAddress(
                        userDetails.getUserId(),
                        addressId,
                        request
                )
        );
    }

    @Operation(summary = "Delete my address")
    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponseDTO> deleteAddress(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("addressId") UUID addressId
    ) {
        return ResponseEntity.ok(
                customerService.deleteAddress(
                        userDetails.getUserId(),
                        addressId
                )
        );
    }
}