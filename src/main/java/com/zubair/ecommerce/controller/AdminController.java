package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.service.AdminService;
import com.zubair.ecommerce.service.OrderService;
import com.zubair.ecommerce.service.ProductService;
import com.zubair.ecommerce.service.impl.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;


@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final ProductService productService;
    private final OrderService orderService;

    @Operation(summary = "List customer accounts")
    @GetMapping("/customers")
    public ResponseEntity<Page<CustomerResponseDTO>> getCustomers(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order) {

        return ResponseEntity.ok(
                adminService.getAllCustomers(
                        pageNumber, pageSize, email, sort, order
                )
        );
    }

    @Operation(summary = "List seller accounts")
    @GetMapping("/sellers")
    public ResponseEntity<Page<SellerResponseDTO>> getSellers(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order) {

        return ResponseEntity.ok(
                adminService.getAllSellers(
                        pageNumber, pageSize, email, sort, order
                )
        );
    }

    @Operation(summary = "Activate a customer or approve a seller")
    @PatchMapping("/user/{userId}/activate")
    public ResponseEntity<ApiResponseDTO> activateUser(
            @PathVariable UUID userId) {

        return ResponseEntity.ok(adminService.activateUser(userId));
    }

    @Operation(summary = "Deactivate a customer or seller")
    @PatchMapping("/user/{userId}/deactivate")
    public ResponseEntity<ApiResponseDTO> deactivateUser(
            @PathVariable UUID userId) {

        return ResponseEntity.ok(adminService.deactivateUser(userId));
    }

    @Operation(summary = "Create a category metadata field")
    @PostMapping("/category/metadata-fields")
    public ResponseEntity<ApiResponseDTO> addMetadataField(
            @Valid @RequestBody MetadataFieldRequestDTO request
    ) {
        ApiResponseDTO response = adminService.addMetadataField(
                request.getName()
        );

        return ResponseEntity
                .status(response.getStatus())
                .body(response);
    }

    @Operation(summary = "List category metadata fields")
    @GetMapping("/category/metadata-fields")
    public ResponseEntity<Page<MetadataFieldResponseDTO>> getMetadataFields(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                adminService.getMetadataFields(
                        pageNumber,
                        pageSize,
                        name,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "Create a root or child category")
    @PostMapping("/category")
    public ResponseEntity<CategoryResponseDTO> addCategory(
            @Valid @RequestBody CategoryRequestDTO request
    ) {
        CategoryResponseDTO response = adminService.addCategory(
                request.getName(),
                request.getParentId()
        );

        return ResponseEntity.status(201).body(response);
    }

    @Operation(summary = "List categories or direct child categories")
    @GetMapping("/category")
    public ResponseEntity<Page<CategoryResponseDTO>> getCategories(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) UUID parentId,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                adminService.getCategories(
                        pageNumber,
                        pageSize,
                        name,
                        parentId,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "View category details and hierarchy")
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<CategoryDetailsResponseDTO> getCategory(
            @PathVariable("categoryId") UUID categoryId
    ) {
        return ResponseEntity.ok(
                adminService.getCategory(categoryId)
        );
    }

    @Operation(summary = "Rename a category")
    @PutMapping("/category/{categoryId}")
    public ResponseEntity<CategoryResponseDTO> updateCategory(
            @PathVariable("categoryId") UUID categoryId,
            @Valid @RequestBody UpdateCategoryRequestDTO request
    ) {
        return ResponseEntity.ok(
                adminService.updateCategory(
                        categoryId,
                        request.getName()
                )
        );
    }

    @Operation(summary = "Add allowed metadata values to a category")
    @PostMapping("/category/{categoryId}/metadata-fields")
    public ResponseEntity<ApiResponseDTO> addCategoryMetadataValues(
            @PathVariable("categoryId") UUID categoryId,
            @Valid @RequestBody CategoryMetadataValuesRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        adminService.addCategoryMetadataValues(
                                categoryId,
                                request.getMetadataFieldId(),
                                request.getValues()
                        )
                );
    }

    @Operation(summary = "View a category's allowed metadata values")
    @GetMapping("/category/{categoryId}/metadata-fields")
    public ResponseEntity<List<CategoryMetadataValuesResponseDTO>>
    getCategoryMetadataValues(
            @PathVariable("categoryId") UUID categoryId
    ) {
        return ResponseEntity.ok(
                adminService.getCategoryMetadataValues(categoryId)
        );
    }

    @Operation(summary = "Soft-delete a category")
    @DeleteMapping("/category/{categoryId}")
    public ResponseEntity<ApiResponseDTO> deleteCategory(
            @PathVariable("categoryId") UUID categoryId
    ) {
        return ResponseEntity.ok(
                adminService.deleteCategory(categoryId)
        );
    }

    @Operation(summary = "Append allowed values to existing category metadata")
    @PutMapping("/category/{categoryId}/metadata-fields")
    public ResponseEntity<ApiResponseDTO> updateCategoryMetadataValues(
            @PathVariable("categoryId") UUID categoryId,
            @Valid @RequestBody CategoryMetadataValuesRequestDTO request
    ) {
        return ResponseEntity.ok(
                adminService.updateCategoryMetadataValues(
                        categoryId,
                        request.getMetadataFieldId(),
                        request.getValues()
                )
        );
    }

    @Operation(summary = "Activate a product")
    @PutMapping("/products/{productId}/activate")
    public ResponseEntity<ApiResponseDTO> activateProduct(
            @PathVariable("productId") UUID productId
    ) {
        return ResponseEntity.ok(
                productService.activateProduct(productId)
        );
    }

    @Operation(summary = "Deactivate a product")
    @PutMapping("/products/{productId}/deactivate")
    public ResponseEntity<ApiResponseDTO> deactivateProduct(
            @PathVariable("productId") UUID productId
    ) {
        return ResponseEntity.ok(
                productService.deactivateProduct(productId)
        );
    }

    @Operation(summary = "View product details as admin")
    @GetMapping("/products/{productId}")
    public ResponseEntity<AdminProductResponseDTO> getProduct(
            @PathVariable("productId") UUID productId
    ) {
        return ResponseEntity.ok(
                productService.getProductForAdmin(productId)
        );
    }

    @Operation(summary = "List active products as admin")
    @GetMapping("/products")
    public ResponseEntity<Page<AdminProductResponseDTO>> getProducts(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID sellerId,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String order
    ) {
        return ResponseEntity.ok(
                productService.getProductsForAdmin(
                        pageNumber,
                        pageSize,
                        name,
                        categoryId,
                        sellerId,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "View a variation's primary image as admin")
    @GetMapping(
            "/products/{productId}/variations/{variationId}/primary-image"
    )
    public ResponseEntity<Resource> getVariationPrimaryImage(
            @PathVariable("productId") UUID productId,
            @PathVariable("variationId") UUID variationId
    ) {
        Resource image = productService
                .getVariationPrimaryImageForAdmin(
                        productId,
                        variationId
                );

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(image);
    }

    @Operation(summary = "List orders across customers")
    @GetMapping("/orders")
    public ResponseEntity<Page<AdminOrderResponseDTO>> getOrders(
            @RequestParam(required = false) UUID customerUserId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "createdDate") String sort,
            @RequestParam(defaultValue = "DESC") String order
    ) {
        return ResponseEntity.ok(
                orderService.getOrdersForAdmin(
                        customerUserId,
                        pageNumber,
                        pageSize,
                        sort,
                        order
                )
        );
    }

    @Operation(summary = "Update an order item's status as admin")
    @PatchMapping("/orders/items/{itemId}/status")
    public ResponseEntity<ApiResponseDTO> changeOrderItemStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("itemId") UUID itemId,
            @Valid @RequestBody UpdateOrderStatusRequestDTO request
    ) {
        return ResponseEntity.ok(
                orderService.changeAdminOrderItemStatus(
                        userDetails.getUserId(),
                        itemId,
                        request
                )
        );
    }


}