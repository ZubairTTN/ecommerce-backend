package com.zubair.ecommerce.controller;

import com.zubair.ecommerce.dto.CustomerResponseDTO;
import com.zubair.ecommerce.dto.SellerResponseDTO;
import com.zubair.ecommerce.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import java.util.UUID;


@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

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
}