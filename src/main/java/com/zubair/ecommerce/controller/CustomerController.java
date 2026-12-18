package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.service.*;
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
import org.springframework.http.HttpStatus;

import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final ProductService productService;
    private final CartService cartService;
    private final OrderService orderService;
    private final ProductReviewService productReviewService;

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

    @Operation(summary = "View an available product")
    @GetMapping("/products/{productId}")
    public ResponseEntity<CustomerProductResponseDTO> getProduct(
            @PathVariable("productId") UUID productId
    ) {
        return ResponseEntity.ok(
                productService.getProductForCustomer(productId)
        );
    }

    @Operation(summary = "Browse available products by category")
    @GetMapping("/products")
    public ResponseEntity<Page<CustomerProductResponseDTO>> getProducts(
            @RequestParam("categoryId") UUID categoryId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                productService.getProductsForCustomer(
                        categoryId,
                        pageNumber,
                        pageSize,
                        name,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "View similar available products")
    @GetMapping("/products/{productId}/similar")
    public ResponseEntity<Page<CustomerProductResponseDTO>> getSimilarProducts(
            @PathVariable("productId") UUID productId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                productService.getSimilarProducts(
                        productId,
                        pageNumber,
                        pageSize,
                        name,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "View filtering options for a category")
    @GetMapping("/categories/{categoryId}/filters")
    public ResponseEntity<CategoryFilterResponseDTO> getCategoryFilters(
            @PathVariable("categoryId") UUID categoryId
    ) {
        return ResponseEntity.ok(
                productService.getCategoryFilters(categoryId)
        );
    }

    @Operation(summary = "Add a variation to my cart")
    @PostMapping("/cart")
    public ResponseEntity<ApiResponseDTO> addToCart(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AddToCartRequestDTO request
    ) {
        ApiResponseDTO response = cartService.addToCart(
                userDetails.getUserId(),
                request
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "View my cart")
    @GetMapping("/cart")
    public ResponseEntity<CartResponseDTO> getCart(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                cartService.getCart(userDetails.getUserId())
        );
    }

    @Operation(summary = "Update an item's quantity in my cart")
    @PutMapping("/cart/{variationId}")
    public ResponseEntity<ApiResponseDTO> updateCartQuantity(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("variationId") UUID variationId,
            @Valid @RequestBody UpdateCartQuantityRequestDTO request
    ) {
        return ResponseEntity.ok(
                cartService.updateQuantity(
                        userDetails.getUserId(),
                        variationId,
                        request
                )
        );
    }

    @Operation(summary = "Remove an item from my cart")
    @DeleteMapping("/cart/{variationId}")
    public ResponseEntity<ApiResponseDTO> removeCartItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("variationId") UUID variationId
    ) {
        return ResponseEntity.ok(
                cartService.removeItem(
                        userDetails.getUserId(),
                        variationId
                )
        );
    }

    @Operation(summary = "Empty my cart")
    @DeleteMapping("/cart")
    public ResponseEntity<ApiResponseDTO> emptyCart(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                cartService.emptyCart(userDetails.getUserId())
        );
    }

    @Operation(summary = "Place an order for my cart")
    @PostMapping("/orders")
    public ResponseEntity<PlaceOrderResponseDTO> placeOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody PlaceOrderRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        orderService.placeOrder(
                                userDetails.getUserId(),
                                request
                        )
                );
    }

    @Operation(summary = "View my order")
    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderResponseDTO> getOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("orderId") UUID orderId
    ) {
        return ResponseEntity.ok(
                orderService.getOrder(
                        userDetails.getUserId(),
                        orderId
                )
        );
    }

    @Operation(summary = "View my order history")
    @GetMapping("/orders")
    public ResponseEntity<Page<OrderResponseDTO>> getOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "createdDate") String sort,
            @RequestParam(defaultValue = "DESC") String order
    ) {
        return ResponseEntity.ok(
                orderService.getOrders(
                        userDetails.getUserId(),
                        pageNumber,
                        pageSize,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "Order selected items from my cart")
    @PostMapping("/orders/partial")
    public ResponseEntity<PlaceOrderResponseDTO> placePartialCartOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody PartialCartOrderRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        orderService.placePartialCartOrder(
                                userDetails.getUserId(),
                                request
                        )
                );
    }

    @Operation(summary = "Order a variation directly")
    @PostMapping("/orders/direct")
    public ResponseEntity<PlaceOrderResponseDTO> placeDirectOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody DirectOrderRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        orderService.placeDirectOrder(
                                userDetails.getUserId(),
                                request
                        )
                );
    }

    @Operation(summary = "Cancel my order item")
    @PatchMapping("/orders/items/{itemId}/cancel")
    public ResponseEntity<ApiResponseDTO> cancelOrderItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("itemId") UUID itemId
    ) {
        return ResponseEntity.ok(
                orderService.cancelOrderItem(
                        userDetails.getUserId(),
                        itemId
                )
        );
    }

    @Operation(summary = "Request a return for my delivered item")
    @PatchMapping("/orders/items/{itemId}/return")
    public ResponseEntity<ApiResponseDTO> requestOrderItemReturn(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("itemId") UUID itemId
    ) {
        return ResponseEntity.ok(
                orderService.requestOrderItemReturn(
                        userDetails.getUserId(),
                        itemId
                )
        );
    }

    @Operation(summary = "Add or move a variation to my wishlist")
    @PostMapping("/wishlist/{variationId}")
    public ResponseEntity<ApiResponseDTO> addToWishlist(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("variationId") UUID variationId
    ) {
        ApiResponseDTO response = cartService.addToWishlist(
                userDetails.getUserId(),
                variationId
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "View my wishlist")
    @GetMapping("/wishlist")
    public ResponseEntity<List<WishlistItemResponseDTO>> getWishlist(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                cartService.getWishlist(userDetails.getUserId())
        );
    }

    @Operation(summary = "Remove an item from my wishlist")
    @DeleteMapping("/wishlist/{variationId}")
    public ResponseEntity<ApiResponseDTO> removeWishlistItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("variationId") UUID variationId
    ) {
        return ResponseEntity.ok(
                cartService.removeWishlistItem(
                        userDetails.getUserId(),
                        variationId
                )
        );
    }

    @Operation(summary = "View an available variation's primary image")
    @GetMapping(
            "/products/{productId}/variations/{variationId}/primary-image"
    )
    public ResponseEntity<Resource> getVariationPrimaryImage(
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId
    ) {
        Resource image = productService
                .getVariationPrimaryImageForCustomer(
                        productId,
                        variationId
                );

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(image);
    }

    @Operation(summary = "List an available variation's secondary images")
    @GetMapping(
            "/products/{productId}/variations/{variationId}/secondary-images"
    )
    public ResponseEntity<List<String>> getSecondaryImages(
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId
    ) {
        return ResponseEntity.ok(
                productService.getSecondaryImageNamesForCustomer(
                        productId,
                        variationId
                )
        );
    }

    @Operation(summary = "View an available variation's secondary image")
    @GetMapping(
            "/products/{productId}/variations/{variationId}/secondary-images/{filename}"
    )
    public ResponseEntity<Resource> getSecondaryImage(
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId,
            @PathVariable("filename") String filename
    ) {
        Resource image = productService.getSecondaryImageForCustomer(
                productId,
                variationId,
                filename
        );

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(image);
    }

    @Operation(summary = "Add a product review")
    @PostMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponseDTO> addProductReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") UUID productId,
            @Valid @RequestBody ProductReviewRequestDTO request
    ) {
        ApiResponseDTO response = productReviewService.addReview(
                userDetails.getUserId(),
                productId,
                request
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "View product reviews")
    @GetMapping("/products/{productId}/reviews")
    public ResponseEntity<Page<ProductReviewResponseDTO>> getProductReviews(
            @PathVariable("productId") UUID productId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize
    ) {
        return ResponseEntity.ok(
                productReviewService.getReviews(
                        productId,
                        pageNumber,
                        pageSize
                )
        );
    }


}