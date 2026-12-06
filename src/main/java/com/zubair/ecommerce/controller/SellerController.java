package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.service.ProductService;
import com.zubair.ecommerce.service.SellerService;
import com.zubair.ecommerce.service.impl.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/seller")
@RequiredArgsConstructor
public class SellerController {

    private final SellerService sellerService;
    private final ProductService productService;

    @Operation(summary = "View my seller profile")
    @GetMapping("/profile")
    public ResponseEntity<SellerResponseDTO> getProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                sellerService.getProfile(userDetails.getUserId())
        );
    }


    @Operation(summary = "Update my seller profile")
    @PatchMapping("/profile")
    public ResponseEntity<SellerResponseDTO> updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateSellerProfileRequestDTO request
    ) {
        return ResponseEntity.ok(
                sellerService.updateProfile(
                        userDetails.getUserId(),
                        request
                )
        );
    }

    @Operation(summary = "Update my office address")
    @PutMapping("/address")
    public ResponseEntity<ApiResponseDTO> updateAddress(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AddressDTO request
    ) {
        return ResponseEntity.ok(
                sellerService.updateAddress(
                        userDetails.getUserId(),
                        request
                )
        );
    }

    @Operation(summary = "List leaf categories with metadata for sellers")
    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDetailsResponseDTO>> getCategories() {

        return ResponseEntity.ok(
                sellerService.getCategories()
        );
    }

    @Operation(summary = "Create a product awaiting admin activation")
    @PostMapping("/products")
    public ResponseEntity<ApiResponseDTO> createProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ProductRequestDTO request
    ) {
        ApiResponseDTO response = productService.createProduct(
                userDetails.getUserId(),
                request
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }


}