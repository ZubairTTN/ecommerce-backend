package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.entity.*;
import com.zubair.ecommerce.repository.projection.PriceRangeProjection;
import com.zubair.ecommerce.service.MessageService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.*;

import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.*;
import com.zubair.ecommerce.service.EmailService;
import com.zubair.ecommerce.service.ImageUploadService;
import com.zubair.ecommerce.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final MessageService messageService;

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
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        boolean currentlyActive = Boolean.TRUE.equals(
                product.getIsActive()
        );

        if (currentlyActive == active) {
            throw new ApiException(
                    messageService.get(
                            active
                                    ? "product.already-active"
                                    : "product.already-inactive"
                    ),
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
                messageService.get(
                        active
                                ? "product.activated"
                                : "product.deactivated"
                ),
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
                log.warn(
                        "Variation metadata rejected: productId={}, categoryId={}, fieldId={}",
                        product.getId(),
                        product.getCategory().getId(),
                        field.getId()
                );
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
        log.info(
                "Variation creation requested: userId={}, productId={}",
                userId,
                productId
        );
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

        log.debug(
                "Variation metadata validated: productId={}, fieldCount={}",
                productId,
                metadata.size()
        );

        ProductVariations variation = new ProductVariations();

        variation.setProduct(product);
        variation.setQuantityAvailable(request.getQuantityAvailable());
        variation.setPrice(request.getPrice());
        variation.setMetadata(metadata);
        variation.setIsActive(true);

        variationsRepository.save(variation);

        UUID variationId = variation.getId();

        log.debug(
                "Variation persisted in current transaction: productId={}, variationId={}",
                productId,
                variationId
        );

        registerVariationImageCleanup(productId, variationId);

        String primaryFilename = imageUploadService.storeVariationImage(
                productId,
                variationId,
                primaryImage,
                true
        );

        variation.setPrimaryImageName(primaryFilename);

        log.debug(
                "Primary image stored: productId={}, variationId={}",
                productId,
                variationId
        );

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
        log.debug(
                "Variation images stored: variationId={}, secondaryImageCount={}",
                variationId,
                secondaryImages == null ? 0 : secondaryImages.size()
        );

        variationsRepository.flush();

        log.info(
                "Variation prepared for commit: productId={}, variationId={}",
                productId,
                variationId
        );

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

                        if (status == STATUS_COMMITTED) {
                            log.info(
                                    "Variation creation committed: productId={}, variationId={}",
                                    productId,
                                    variationId
                            );
                            return;
                        }

                        if (status != STATUS_ROLLED_BACK) {
                            log.warn(
                                    "Variation transaction outcome unknown: productId={}, variationId={}",
                                    productId,
                                    variationId
                            );
                            return;
                        }

                        log.warn(
                                "Variation creation rolled back; cleaning images: productId={}, variationId={}",
                                productId,
                                variationId
                        );

                        try {
                            imageUploadService.deleteVariationImages(
                                    productId,
                                    variationId
                            );

                            log.debug(
                                    "Rolled-back variation images cleaned: variationId={}",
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

    @Override
    @Transactional
    public ApiResponseDTO deleteProduct(
            UUID userId,
            UUID productId
    ) {
        log.info(
                "Product deletion requested: userId={}, productId={}",
                userId,
                productId
        );

        Product product = getOwnedProduct(userId, productId);

        product.setIsDeleted(true);
        product.setIsActive(false);

        log.debug(
                "Product marked for soft deletion: productId={}",
                productId
        );

        return new ApiResponseDTO(
                messageService.get("product.deleted"),
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO updateProduct(
            UUID userId,
            UUID productId,
            UpdateProductRequestDTO request
    ) {
        log.info(
                "Product update requested: userId={}, productId={}",
                userId,
                productId
        );

        Product product = getOwnedProduct(userId, productId);

        boolean noUpdatesProvided =
                request.getName() == null
                        && request.getDescription() == null
                        && request.getCancellable() == null
                        && request.getReturnable() == null;

        if (noUpdatesProvided) {
            throw new ApiException(
                    messageService.get("product.update-empty"),
                    400
            );
        }

        if (request.getName() != null) {
            String updatedName = request.getName().trim();

            boolean duplicateExists = productRepository
                    .existsByNameIgnoreCaseAndBrandIgnoreCaseAndCategory_IdAndSeller_IdAndIdNotAndIsDeletedFalse(
                            updatedName,
                            product.getBrand(),
                            product.getCategory().getId(),
                            product.getSeller().getId(),
                            product.getId()
                    );

            if (duplicateExists) {
                throw new ApiException(
                        messageService.get("product.duplicate"),
                        409
                );
            }

            product.setName(updatedName);
        }

        if (request.getDescription() != null) {
            product.setDesc(request.getDescription().trim());
        }

        if (request.getCancellable() != null) {
            product.setIsCancellable(request.getCancellable());
        }

        if (request.getReturnable() != null) {
            product.setIsReturnable(request.getReturnable());
        }

        log.debug(
                "Product changes prepared: productId={}",
                productId
        );

        return new ApiResponseDTO(
                messageService.get("product.updated"),
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO updateVariation(
            UUID userId,
            UUID productId,
            UUID variationId,
            UpdateProductVariationRequestDTO request
    ) {
        log.info(
                "Variation update requested: userId={}, productId={}, variationId={}",
                userId,
                productId,
                variationId
        );

        Product product = getOwnedProduct(userId, productId);

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ApiException(
                    messageService.get("product.must-be-active"),
                    400
            );
        }

        ProductVariations variation = variationsRepository
                .findByIdForUpdate(variationId)
                .filter(item -> item.getProduct().getId().equals(productId))
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        boolean noUpdatesProvided =
                request.getQuantityAvailable() == null
                        && request.getPrice() == null
                        && request.getMetadata() == null
                        && request.getActive() == null;

        if (noUpdatesProvided) {
            throw new ApiException(
                    messageService.get("product.update-empty"),
                    400
            );
        }

        if (request.getMetadata() != null) {
            Map<String, String> validatedMetadata =
                    validateVariationMetadata(
                            product,
                            request.getMetadata()
                    );

            variation.setMetadata(validatedMetadata);
        }

        if (request.getQuantityAvailable() != null) {
            variation.setQuantityAvailable(
                    request.getQuantityAvailable()
            );
        }

        if (request.getPrice() != null) {
            variation.setPrice(request.getPrice());
        }

        if (request.getActive() != null) {
            variation.setIsActive(request.getActive());
        }

        log.debug(
                "Variation changes prepared: productId={}, variationId={}",
                productId,
                variationId
        );

        return new ApiResponseDTO(
                messageService.get("variation.updated"),
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO replaceVariationPrimaryImage(
            UUID userId,
            UUID productId,
            UUID variationId,
            MultipartFile primaryImage
    ) {
        log.info(
                "Primary image replacement requested: userId={}, productId={}, variationId={}",
                userId,
                productId,
                variationId
        );

        Product product = productRepository
                .findUndeletedByIdForUpdate(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        if (!product.getSeller().getUser().getId().equals(userId)) {
            throw new ApiException(
                    "You can only update your own products",
                    403
            );
        }

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ApiException(
                    messageService.get("product.must-be-active"),
                    400
            );
        }

        ProductVariations variation = variationsRepository
                .findByIdAndProduct_Id(variationId, productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        String oldFilename = variation.getPrimaryImageName();

        String newFilename = imageUploadService.storeVariationImage(
                productId,
                variationId,
                primaryImage,
                true
        );

        registerPrimaryImageReplacementCleanup(
                productId,
                variationId,
                oldFilename,
                newFilename
        );

        variation.setPrimaryImageName(newFilename);

        variationsRepository.flush();

        log.debug(
                "Primary image replacement prepared: variationId={}",
                variationId
        );

        return new ApiResponseDTO(
                messageService.get("variation.image-updated"),
                200
        );
    }

    private void registerPrimaryImageReplacementCleanup(
            UUID productId,
            UUID variationId,
            String oldFilename,
            String newFilename
    ) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {
                        String filenameToDelete;

                        if (status == STATUS_COMMITTED) {
                            filenameToDelete = oldFilename;

                            log.info(
                                    "Primary image replacement committed: variationId={}",
                                    variationId
                            );
                        } else if (status == STATUS_ROLLED_BACK) {
                            filenameToDelete = newFilename;

                            log.warn(
                                    "Primary image replacement rolled back: variationId={}",
                                    variationId
                            );
                        } else {
                            log.warn(
                                    "Primary image transaction outcome unknown; retaining files: variationId={}",
                                    variationId
                            );
                            return;
                        }

                        try {
                            imageUploadService.deleteVariationImage(
                                    productId,
                                    variationId,
                                    filenameToDelete
                            );
                        } catch (RuntimeException exception) {
                            log.error(
                                    "Image cleanup failed: productId={}, variationId={}, filename={}",
                                    productId,
                                    variationId,
                                    filenameToDelete,
                                    exception
                            );
                        }
                    }
                }
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Resource getVariationPrimaryImage(
            UUID userId,
            UUID productId,
            UUID variationId
    ) {
        getOwnedProduct(userId, productId);

        ProductVariations variation = variationsRepository
                .findByIdAndProduct_Id(variationId, productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        log.debug(
                "Reading primary image: productId={}, variationId={}",
                productId,
                variationId
        );

        return imageUploadService.getVariationImage(
                productId,
                variationId,
                variation.getPrimaryImageName()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AdminProductResponseDTO getProductForAdmin(UUID productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        return toAdminProductResponse(product);
    }

    private AdminProductResponseDTO toAdminProductResponse(
            Product product
    ) {
        List<ProductVariationSummaryDTO> variations =
                variationsRepository
                        .findByProduct_IdOrderByIdAsc(product.getId())
                        .stream()
                        .map(variation ->
                                new ProductVariationSummaryDTO(
                                        variation.getId(),
                                        variation.getMetadata(),
                                        variation.getQuantityAvailable(),
                                        variation.getPrice(),
                                        Boolean.TRUE.equals(
                                                variation.getIsActive()
                                        ),
                                        variation.getPrimaryImageName()
                                ))
                        .toList();

        return new AdminProductResponseDTO(
                toProductResponse(product),
                Boolean.TRUE.equals(product.getIsDeleted()),
                variations
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminProductResponseDTO> getProductsForAdmin(
            int pageNumber,
            int pageSize,
            String name,
            UUID categoryId,
            UUID sellerId,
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

        Page<Product> products = productRepository.findProductsForAdmin(
                searchName,
                categoryId,
                sellerId,
                pageable
        );

        log.debug(
                "Admin product page loaded: pageNumber={}, pageSize={}, returned={}, total={}",
                pageNumber,
                pageSize,
                products.getNumberOfElements(),
                products.getTotalElements()
        );

        return products.map(this::toAdminProductResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource getVariationPrimaryImageForAdmin(
            UUID productId,
            UUID variationId
    ) {
        if (!productRepository.existsById(productId)) {
            throw new ApiException(
                    messageService.get("product.not-found"),
                    404
            );
        }

        ProductVariations variation = variationsRepository
                .findByIdAndProduct_Id(variationId, productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        log.debug(
                "Admin reading primary image: productId={}, variationId={}",
                productId,
                variationId
        );

        return imageUploadService.getVariationImage(
                productId,
                variationId,
                variation.getPrimaryImageName()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProductResponseDTO getProductForCustomer(
            UUID productId
    ) {
        Product product = productRepository
                .findByIdAndIsDeletedFalseAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        return toCustomerProductResponse(product);
    }

    private Set<UUID> collectCategoryIds(UUID categoryId) {

        if (!categoryRepository.existsByIdAndIsDeletedFalse(categoryId)) {
            throw new ApiException(
                    messageService.get("category.not-found"),
                    404
            );
        }

        Set<UUID> categoryIds = new LinkedHashSet<>();
        categoryIds.add(categoryId);

        List<UUID> currentLevel = List.of(categoryId);

        while (!currentLevel.isEmpty()) {
            List<Category> children = categoryRepository
                    .findByParentCategory_IdInAndIsDeletedFalse(
                            currentLevel
                    );

            currentLevel = children.stream()
                    .map(Category::getId)
                    .filter(categoryIds::add)
                    .toList();
        }

        return categoryIds;
    }

    private CustomerProductResponseDTO toCustomerProductResponse(
            Product product
    ) {
        List<ProductVariations> activeVariations = variationsRepository
                .findByProduct_IdAndIsActiveTrueOrderByIdAsc(
                        product.getId()
                );

        if (activeVariations.isEmpty()) {
            throw new ApiException(
                    messageService.get("product.no-active-variations"),
                    404
            );
        }

        List<ProductVariationSummaryDTO> variations =
                activeVariations.stream()
                        .map(variation ->
                                new ProductVariationSummaryDTO(
                                        variation.getId(),
                                        variation.getMetadata(),
                                        variation.getQuantityAvailable(),
                                        variation.getPrice(),
                                        true,
                                        variation.getPrimaryImageName()
                                ))
                        .toList();

        return new CustomerProductResponseDTO(
                toProductResponse(product),
                variations
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerProductResponseDTO> getProductsForCustomer(
            UUID categoryId,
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

        Set<UUID> categoryIds = collectCategoryIds(categoryId);

        String searchName = name == null ? "" : name.strip();

        Page<Product> products = productRepository
                .findProductsForCustomer(
                        categoryIds,
                        searchName,
                        pageable
                );

        log.debug(
                "Customer product page loaded: categoryId={}, categoryCount={}, returned={}, total={}",
                categoryId,
                categoryIds.size(),
                products.getNumberOfElements(),
                products.getTotalElements()
        );

        return products.map(this::toCustomerProductResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerProductResponseDTO> getSimilarProducts(
            UUID productId,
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

        Product currentProduct = productRepository
                .findByIdAndIsDeletedFalseAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        boolean hasActiveVariation = variationsRepository
                .findFirstByProduct_IdAndIsActiveTrue(productId)
                .isPresent();

        if (!hasActiveVariation) {
            throw new ApiException(
                    messageService.get("product.no-active-variations"),
                    404
            );
        }

        String searchName = name == null ? "" : name.strip();

        Page<Product> products = productRepository.findSimilarProducts(
                currentProduct.getCategory().getId(),
                productId,
                searchName,
                pageable
        );

        log.debug(
                "Similar products loaded: productId={}, returned={}, total={}",
                productId,
                products.getNumberOfElements(),
                products.getTotalElements()
        );

        return products.map(this::toCustomerProductResponse);
    }

    private List<CategoryMetadataValuesResponseDTO> getFilterMetadata(
            UUID categoryId
    ) {
        List<CategoryMetadataFieldValues> records =
                metadataValuesRepository.findAllByCategory_Id(
                        categoryId,
                        Sort.by("metadataField.name", "value", "id")
                );

        Map<UUID, CategoryMetadataValuesResponseDTO> grouped =
                new LinkedHashMap<>();

        for (CategoryMetadataFieldValues record : records) {
            CategoryMetadataField field = record.getMetadataField();

            CategoryMetadataValuesResponseDTO response =
                    grouped.get(field.getId());

            if (response == null) {
                response = new CategoryMetadataValuesResponseDTO(
                        field.getId(),
                        field.getName(),
                        new ArrayList<>()
                );

                grouped.put(field.getId(), response);
            }

            response.getValues().add(record.getValue());
        }

        return new ArrayList<>(grouped.values());
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryFilterResponseDTO getCategoryFilters(
            UUID categoryId
    ) {
        Set<UUID> categoryIds = collectCategoryIds(categoryId);

        List<CategoryMetadataValuesResponseDTO> metadataFields =
                getFilterMetadata(categoryId);

        List<String> brands = productRepository.findAvailableBrands(
                categoryIds
        );

        PriceRangeProjection priceRange =
                variationsRepository.findAvailablePriceRange(
                        categoryIds
                );

        log.debug(
                "Category filters loaded: categoryId={}, categoryCount={}, metadataFieldCount={}, brandCount={}",
                categoryId,
                categoryIds.size(),
                metadataFields.size(),
                brands.size()
        );

        return new CategoryFilterResponseDTO(
                categoryId,
                metadataFields,
                brands,
                priceRange.getMinPrice(),
                priceRange.getMaxPrice()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Resource getVariationPrimaryImageForCustomer(
            UUID productId,
            UUID variationId
    ) {
        ProductVariations variation = getCustomerVisibleVariation(
                productId,
                variationId
        );

        log.debug(
                "Customer reading primary image: productId={}, variationId={}",
                productId,
                variationId
        );

        return imageUploadService.getVariationImage(
                productId,
                variationId,
                variation.getPrimaryImageName()
        );
    }

    private ProductVariations getCustomerVisibleVariation(
            UUID productId,
            UUID variationId
    ) {
        productRepository
                .findByIdAndIsDeletedFalseAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("product.not-found"),
                                404
                        ));

        return variationsRepository
                .findByIdAndProduct_IdAndIsActiveTrue(
                        variationId,
                        productId
                )
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getSecondaryImageNamesForCustomer(
            UUID productId,
            UUID variationId
    ) {
        getCustomerVisibleVariation(productId, variationId);

        List<String> filenames = imageUploadService
                .getSecondaryImageNames(productId, variationId);

        log.debug(
                "Customer secondary images listed: productId={}, variationId={}, count={}",
                productId,
                variationId,
                filenames.size()
        );

        return filenames;
    }

    @Override
    @Transactional(readOnly = true)
    public Resource getSecondaryImageForCustomer(
            UUID productId,
            UUID variationId,
            String filename
    ) {
        getCustomerVisibleVariation(productId, variationId);

        List<String> secondaryImages = imageUploadService
                .getSecondaryImageNames(productId, variationId);

        if (!secondaryImages.contains(filename)) {
            throw new ApiException(
                    messageService.get("image.secondary-not-found"),
                    404
            );
        }

        log.debug(
                "Customer reading secondary image: productId={}, variationId={}",
                productId,
                variationId
        );

        return imageUploadService.getVariationImage(
                productId,
                variationId,
                filename
        );
    }

}