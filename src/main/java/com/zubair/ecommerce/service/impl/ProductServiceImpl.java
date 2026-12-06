package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.ProductRequestDTO;
import com.zubair.ecommerce.entity.Category;
import com.zubair.ecommerce.entity.Product;
import com.zubair.ecommerce.entity.Seller;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.CategoryRepository;
import com.zubair.ecommerce.repository.ProductRepository;
import com.zubair.ecommerce.repository.SellerRepository;
import com.zubair.ecommerce.service.EmailService;
import com.zubair.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final SellerRepository sellerRepository;
    private final CategoryRepository categoryRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public ApiResponseDTO createProduct(
            UUID userId,
            ProductRequestDTO request
    ) {
        Seller seller = sellerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Seller profile not found", 404));

        if (!seller.isApproved() || !seller.getUser().isActive()) {
            throw new ApiException(
                    "Seller account must be approved and active",
                    403
            );
        }

        Category category = categoryRepository
                .findByIdAndIsDeletedFalse(request.getCategoryId())
                .orElseThrow(() ->
                        new ApiException("Category not found", 404));

        if (categoryRepository
                .existsByParentCategory_IdAndIsDeletedFalse(category.getId())) {
            throw new ApiException(
                    "Products can only be added to leaf categories",
                    400
            );
        }

        String name = request.getName().strip();
        String brand = request.getBrand().strip();

        boolean duplicate = productRepository
                .existsByNameIgnoreCaseAndBrandIgnoreCaseAndCategory_IdAndSeller_IdAndIsDeletedFalse(
                        name,
                        brand,
                        category.getId(),
                        seller.getId()
                );

        if (duplicate) {
            throw new ApiException(
                    "Product already exists for this seller, brand, and category",
                    409
            );
        }

        Product product = new Product();

        product.setName(name);
        product.setBrand(brand);
        product.setDesc(
                request.getDescription() == null
                        ? null
                        : request.getDescription().strip()
        );
        product.setIsCancellable(
                Boolean.TRUE.equals(request.getCancellable())
        );
        product.setIsReturnable(
                Boolean.TRUE.equals(request.getReturnable())
        );
        product.setIsActive(false);
        product.setIsDeleted(false);
        product.setSeller(seller);
        product.setCategory(category);

        Product savedProduct = productRepository.save(product);

        emailService.sendProductCreatedEmail(
                savedProduct.getId(),
                savedProduct.getName(),
                savedProduct.getBrand(),
                seller.getUser().getEmail()
        );

        return new ApiResponseDTO(
                "Product created successfully and is awaiting activation",
                201
        );
    }
}