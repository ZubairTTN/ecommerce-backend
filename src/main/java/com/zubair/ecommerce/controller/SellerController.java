package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.service.OrderService;
import com.zubair.ecommerce.service.ProductService;
import com.zubair.ecommerce.service.SellerService;
import com.zubair.ecommerce.service.impl.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/seller")
@RequiredArgsConstructor
public class SellerController {

    private final SellerService sellerService;
    private final ProductService productService;
    private final OrderService orderService;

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

    @Operation(summary = "Partially update my office address")
    @PatchMapping("/address")
    public ResponseEntity<ApiResponseDTO> updateAddress(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateSellerAddressRequestDTO request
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

    @Operation(summary = "Create a product variation with images")
    @PostMapping(
            value = "/products/{productId}/variations",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponseDTO> createVariation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @Valid @RequestPart("data") ProductVariationRequestDTO request,
            @RequestPart("primaryImage") MultipartFile primaryImage,
            @RequestPart(
                    value = "secondaryImages",
                    required = false
            ) List<MultipartFile> secondaryImages
    ) {
        ApiResponseDTO response = productService.createVariation(
                userDetails.getUserId(),
                productId,
                request,
                primaryImage,
                secondaryImages
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "View my product")
    @GetMapping("/products/{productId}")
    public ResponseEntity<ProductResponseDTO> getProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId
    ) {
        return ResponseEntity.ok(
                productService.getProduct(
                        userDetails.getUserId(),
                        productId
                )
        );
    }

    @Operation(summary = "View one variation of my product")
    @GetMapping("/products/{productId}/variations/{variationId}")
    public ResponseEntity<ProductVariationResponseDTO> getVariation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId
    ) {
        return ResponseEntity.ok(
                productService.getVariation(
                        userDetails.getUserId(),
                        productId,
                        variationId
                )
        );
    }

    @Operation(summary = "List my undeleted products")
    @GetMapping("/products")
    public ResponseEntity<Page<ProductResponseDTO>> getProducts(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                productService.getProducts(
                        userDetails.getUserId(),
                        pageNumber,
                        pageSize,
                        name,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "List variations of my product")
    @GetMapping("/products/{productId}/variations")
    public ResponseEntity<Page<ProductVariationResponseDTO>> getVariations(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                productService.getVariations(
                        userDetails.getUserId(),
                        productId,
                        pageNumber,
                        pageSize,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "Delete my product")
    @DeleteMapping("/products/{productId}")
    public ResponseEntity<ApiResponseDTO> deleteProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId
    ) {
        return ResponseEntity.ok(
                productService.deleteProduct(
                        userDetails.getUserId(),
                        productId
                )
        );
    }

    @Operation(summary = "Update my product")
    @PatchMapping("/products/{productId}")
    public ResponseEntity<ApiResponseDTO> updateProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @Valid @RequestBody UpdateProductRequestDTO request
    ) {
        return ResponseEntity.ok(
                productService.updateProduct(
                        userDetails.getUserId(),
                        productId,
                        request
                )
        );
    }

    @Operation(summary = "Update my product variation")
    @PatchMapping("/products/{productId}/variations/{variationId}")
    public ResponseEntity<ApiResponseDTO> updateVariation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId,
            @Valid @RequestBody UpdateProductVariationRequestDTO request
    ) {
        return ResponseEntity.ok(
                productService.updateVariation(
                        userDetails.getUserId(),
                        productId,
                        variationId,
                        request
                )
        );
    }

    @Operation(summary = "Replace my variation's primary image")
    @PatchMapping(
            value = "/products/{productId}/variations/{variationId}/primary-image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponseDTO> replaceVariationPrimaryImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId,
            @RequestPart("primaryImage") MultipartFile primaryImage
    ) {
        return ResponseEntity.ok(
                productService.replaceVariationPrimaryImage(
                        userDetails.getUserId(),
                        productId,
                        variationId,
                        primaryImage
                )
        );
    }

    @Operation(summary = "View my variation's primary image")
    @GetMapping(
            "/products/{productId}/variations/{variationId}/primary-image"
    )
    public ResponseEntity<Resource> getVariationPrimaryImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId
    ) {
        Resource image = productService.getVariationPrimaryImage(
                userDetails.getUserId(),
                productId,
                variationId
        );

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(image);
    }

    @Operation(summary = "View purchases of my products")
    @GetMapping("/orders")
    public ResponseEntity<Page<SellerOrderItemResponseDTO>> getOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "createdDate") String sort,
            @RequestParam(defaultValue = "DESC") String order
    ) {
        return ResponseEntity.ok(
                orderService.getSellerOrderItems(
                        userDetails.getUserId(),
                        pageNumber,
                        pageSize,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "Update my order item's fulfilment or return status")
    @PatchMapping("/orders/items/{itemId}/status")
    public ResponseEntity<ApiResponseDTO> changeOrderItemStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("itemId") UUID itemId,
            @Valid @RequestBody UpdateOrderStatusRequestDTO request
    ) {
        return ResponseEntity.ok(
                orderService.changeSellerOrderItemStatus(
                        userDetails.getUserId(),
                        itemId,
                        request
                )
        );
    }


}