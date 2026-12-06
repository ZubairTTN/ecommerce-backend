package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.service.CustomerService;
import com.zubair.ecommerce.service.impl.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;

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

    @Operation(summary = "Add or restore my address")
    @PostMapping("/addresses")
    public ResponseEntity<ApiResponseDTO> addAddress(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AddressDTO request
    ) {
        ApiResponseDTO response = customerService.addAddress(
                userDetails.getUserId(),
                request
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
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

    @Operation(summary = "Browse root categories or immediate children")
    @GetMapping("/categories")
    public ResponseEntity<List<CategoryResponseDTO>> getCategories(
            @RequestParam(required = false) UUID categoryId
    ) {
        return ResponseEntity.ok(
                customerService.getCategories(categoryId)
        );
    }
}