package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.dto.ProductRequestDTO;
import com.zubair.ecommerce.dto.ProductVariationResponseDTO;
import com.zubair.ecommerce.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.Set;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.*;
import com.zubair.ecommerce.dto.CategoryResponseDTO;
import com.zubair.ecommerce.dto.ProductResponseDTO;
import com.zubair.ecommerce.service.EmailService;
import com.zubair.ecommerce.service.ImageUploadService;
import com.zubair.ecommerce.service.ProductService;
import com.zubair.ecommerce.dto.ProductVariationRequestDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final SellerRepository sellerRepository;
    private final CategoryRepository categoryRepository;
    private final EmailService emailService;
    private final ProductVariationsRepository variationsRepository;
    private final CategoryMetadataFieldRepository metadataFieldRepository;
    private final CategoryMetadataFieldValuesRepository metadataValuesRepository;
    private final ImageUploadService imageUploadService;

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

    @Override
    @Transactional
    public ApiResponseDTO activateProduct(UUID productId) {
        return changeProductStatus(productId, true);
    }

    @Override
    @Transactional
    public ApiResponseDTO deactivateProduct(UUID productId) {
        return changeProductStatus(productId, false);
    }

    private ApiResponseDTO changeProductStatus(
            UUID productId,
            boolean active
    ) {
        Product product = productRepository
                .findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() ->
                        new ApiException("Product not found", 404));

        boolean currentlyActive = Boolean.TRUE.equals(
                product.getIsActive()
        );

        if (currentlyActive == active) {
            throw new ApiException(
                    active
                            ? "Product is already active"
                            : "Product is already inactive",
                    400
            );
        }

        product.setIsActive(active);

        emailService.sendProductStatusChangedEmail(
                product.getSeller().getUser().getEmail(),
                product.getId(),
                product.getName(),
                active
        );

        return new ApiResponseDTO(
                active
                        ? "Product activated successfully"
                        : "Product deactivated successfully",
                200
        );
    }

    private Map<String, String> validateVariationMetadata(
            Product product,
            Map<String, String> metadata
    ) {
        if (metadata == null || metadata.isEmpty()) {
            throw new ApiException(
                    "At least one metadata field is required",
                    400
            );
        }

        Map<String, String> normalizedMetadata = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : metadata.entrySet()) {

            String fieldName = entry.getKey();
            String value = entry.getValue();

            if (fieldName == null || fieldName.isBlank()
                    || value == null || value.isBlank()) {
                throw new ApiException(
                        "Metadata field names and values must not be blank",
                        400
                );
            }

            CategoryMetadataField field = metadataFieldRepository
                    .findByNameIgnoreCase(fieldName.strip())
                    .orElseThrow(() ->
                            new ApiException(
                                    "Unknown metadata field: " + fieldName,
                                    400
                            ));

            String normalizedValue = value.strip();

            boolean allowed = metadataValuesRepository
                    .existsByCategory_IdAndMetadataField_IdAndValueIgnoreCase(
                            product.getCategory().getId(),
                            field.getId(),
                            normalizedValue
                    );

            if (!allowed) {
                throw new ApiException(
                        "Value '" + normalizedValue
                                + "' is not allowed for field '"
                                + field.getName()
                                + "' in this category",
                        400
                );
            }

            if (normalizedMetadata.containsKey(field.getName())) {
                throw new ApiException(
                        "Metadata field is repeated: " + field.getName(),
                        400
                );
            }

            normalizedMetadata.put(
                    field.getName(),
                    normalizedValue
            );
        }

        ProductVariations existingVariation = variationsRepository
                .findFirstByProduct_IdOrderByIdAsc(product.getId())
                .orElse(null);

        if (existingVariation != null
                && !existingVariation.getMetadata().keySet()
                .equals(normalizedMetadata.keySet())) {
            throw new ApiException(
                    "All variations of a product must use the same metadata fields",
                    400
            );
        }

        return normalizedMetadata;
    }

    @Override
    @Transactional
    public ApiResponseDTO createVariation(
            UUID userId,
            UUID productId,
            ProductVariationRequestDTO request,
            MultipartFile primaryImage,
            List<MultipartFile> secondaryImages
    ) {
        Product product = productRepository
                .findUndeletedByIdForUpdate(productId)
                .orElseThrow(() ->
                        new ApiException("Product not found", 404));

        Seller seller = product.getSeller();

        if (!seller.getUser().getId().equals(userId)) {
            throw new ApiException(
                    "You can only add variations to your own products",
                    403
            );
        }

        if (seller.isDeleted()
                || !seller.isApproved()
                || !seller.getUser().isActive()
                || seller.getUser().isDeleted()) {
            throw new ApiException("Seller account is unavailable", 403);
        }

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ApiException(
                    "Product must be active before adding variations",
                    400
            );
        }

        if (product.getCategory().isDeleted()) {
            throw new ApiException("Product category is unavailable", 400);
        }

        if (primaryImage == null || primaryImage.isEmpty()) {
            throw new ApiException("Primary image is required", 400);
        }

        Map<String, String> metadata = validateVariationMetadata(
                product,
                request.getMetadata()
        );

        ProductVariations variation = new ProductVariations();

        variation.setProduct(product);
        variation.setQuantityAvailable(request.getQuantityAvailable());
        variation.setPrice(request.getPrice());
        variation.setMetadata(metadata);
        variation.setIsActive(true);

        variationsRepository.save(variation);

        UUID variationId = variation.getId();

        registerVariationImageCleanup(productId, variationId);

        String primaryFilename = imageUploadService.storeVariationImage(
                productId,
                variationId,
                primaryImage,
                true
        );

        variation.setPrimaryImageName(primaryFilename);

        if (secondaryImages != null) {
            for (MultipartFile image : secondaryImages) {
                imageUploadService.storeVariationImage(
                        productId,
                        variationId,
                        image,
                        false
                );
            }
        }

        variationsRepository.flush();

        return new ApiResponseDTO(
                "Product variation created successfully",
                201
        );
    }

    private void registerVariationImageCleanup(
            UUID productId,
            UUID variationId
    ) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status != STATUS_ROLLED_BACK) {
                            return;
                        }

                        try {
                            imageUploadService.deleteVariationImages(
                                    productId,
                                    variationId
                            );
                        } catch (RuntimeException exception) {
                            log.error(
                                    "Could not clean up files for variation {}",
                                    variationId,
                                    exception
                            );
                        }
                    }
                }
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponseDTO getProduct(
            UUID userId,
            UUID productId
    ) {
        Product product = getOwnedProduct(userId, productId);

        return toProductResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductVariationResponseDTO getVariation(
            UUID userId,
            UUID productId,
            UUID variationId
    ) {
        Product product = getOwnedProduct(userId, productId);

        ProductVariations variation = variationsRepository
                .findByIdAndProduct_Id(variationId, productId)
                .orElseThrow(() ->
                        new ApiException("Product variation not found", 404));

        return toVariationResponse(
                variation,
                toProductResponse(product)
        );
    }

    private Product getOwnedProduct(UUID userId, UUID productId) {

        Product product = productRepository
                .findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() ->
                        new ApiException("Product not found", 404));

        if (!product.getSeller().getUser().getId().equals(userId)) {
            throw new ApiException(
                    "You can only access your own products",
                    403
            );
        }

        return product;
    }

    private ProductResponseDTO toProductResponse(Product product) {

        Category category = product.getCategory();

        CategoryResponseDTO categoryResponse = new CategoryResponseDTO(
                category.getId(),
                category.getName(),
                category.getParentCategory() == null
                        ? null
                        : category.getParentCategory().getId()
        );

        return new ProductResponseDTO(
                product.getId(),
                product.getName(),
                product.getBrand(),
                product.getDesc(),
                Boolean.TRUE.equals(product.getIsActive()),
                Boolean.TRUE.equals(product.getIsCancellable()),
                Boolean.TRUE.equals(product.getIsReturnable()),
                categoryResponse
        );
    }

    private PageRequest buildProductPageRequest(
            int pageNumber,
            int pageSize,
            String sort,
            String order,
            Set<String> allowedSorts
    ) {
        if (pageNumber < 0) {
            throw new ApiException("Page number must not be negative", 400);
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new ApiException("Page size must be between 1 and 100", 400);
        }

        if (!allowedSorts.contains(sort)) {
            throw new ApiException(
                    "Unsupported sort field. Allowed fields: " + allowedSorts,
                    400
            );
        }

        Sort.Direction direction;

        try {
            direction = Sort.Direction.fromString(order);
        } catch (IllegalArgumentException exception) {
            throw new ApiException("Order must be ASC or DESC", 400);
        }

        Sort sorting = Sort.by(direction, sort);

        if (!"id".equals(sort)) {
            sorting = sorting.and(Sort.by("id"));
        }

        return PageRequest.of(pageNumber, pageSize, sorting);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> getProducts(
            UUID userId,
            int pageNumber,
            int pageSize,
            String name,
            String sort,
            String order
    ) {
        PageRequest pageable = buildProductPageRequest(
                pageNumber,
                pageSize,
                sort,
                order,
                Set.of("id", "name", "brand", "createdDate")
        );

        String searchName = name == null ? "" : name.strip();

        return productRepository
                .findBySeller_User_IdAndIsDeletedFalseAndNameContainingIgnoreCase(
                        userId,
                        searchName,
                        pageable
                )
                .map(this::toProductResponse);
    }

    private ProductVariationResponseDTO toVariationResponse(
            ProductVariations variation,
            ProductResponseDTO product
    ) {
        return new ProductVariationResponseDTO(
                variation.getId(),
                variation.getMetadata(),
                variation.getQuantityAvailable(),
                variation.getPrice(),
                Boolean.TRUE.equals(variation.getIsActive()),
                variation.getPrimaryImageName(),
                product
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductVariationResponseDTO> getVariations(
            UUID userId,
            UUID productId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    ) {
        Product product = getOwnedProduct(userId, productId);

        PageRequest pageable = buildProductPageRequest(
                pageNumber,
                pageSize,
                sort,
                order,
                Set.of("id", "price", "quantityAvailable")
        );

        ProductResponseDTO productResponse = toProductResponse(product);

        return variationsRepository.findByProduct_Id(productId, pageable)
                .map(variation ->
                        toVariationResponse(variation, productResponse));
    }


}