package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.entity.*;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.*;
import com.zubair.ecommerce.service.AdminService;
import com.zubair.ecommerce.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zubair.ecommerce.enums.RoleEnums;
import com.zubair.ecommerce.service.EmailService;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    /* this map defines the fields by which an admin is allowed to sort customers and sellers. */
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "user.id",
            "email", "user.email",
            "createdDate", "user.createdDate"
    );

    private final MessageService messageService;
    private final CustomerRepository customerRepository;
    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final AccessTokenRepository accessTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ActivationTokenRepository activationTokenRepository;
    private final EmailService emailService;
    private final CategoryMetadataFieldRepository metadataFieldRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMetadataFieldValuesRepository metadataValuesRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerResponseDTO> getAllCustomers(
            int pageNumber,
            int pageSize,
            String email,
            String sort,
            String order) {

        PageRequest pageable =
                buildPageRequest(pageNumber, pageSize, sort, order);

        String emailFilter = email == null ? "" : email.trim();

        Page<Customer> customers = customerRepository
                .findByUser_EmailContainingIgnoreCaseAndIsDeletedFalseAndUser_IsDeletedFalse(
                        emailFilter,
                        pageable
                );

        Page<CustomerResponseDTO> response = customers.map(customer -> {

            User user = customer.getUser();

            return new CustomerResponseDTO(
                    user.getId(),
                    fullName(user),
                    user.getEmail(),
                    user.isActive(),
                    customer.getContact()
            );
        });

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerResponseDTO> getAllSellers(
            int pageNumber,
            int pageSize,
            String email,
            String sort,
            String order) {

        PageRequest pageable =
                buildPageRequest(pageNumber, pageSize, sort, order);

        String emailFilter = email == null ? "" : email.trim();

        return sellerRepository
                .findByUser_EmailContainingIgnoreCaseAndIsDeletedFalseAndUser_IsDeletedFalse(
                        emailFilter,
                        pageable
                )
                .map(seller -> {
                    User user = seller.getUser();

                    return new SellerResponseDTO(
                            user.getId(),
                            fullName(user),
                            user.getEmail(),
                            user.isActive(),
                            seller.getCompanyName(),
                            seller.getCompanyContact(),
                            companyAddress(user)
                    );
                });
    }

    private PageRequest buildPageRequest(
            int pageNumber,
            int pageSize,
            String sort,
            String order) {

        if (pageNumber < 0 || pageSize < 1) {
            throw new ApiException(
                    "pageNumber must be non-negative and pageSize must be positive",
                    400
            );
        }

        String property = SORT_FIELDS.get(sort);

        if (property == null) {
            throw new ApiException(
                    "Sort must be id, email, or createdDate",
                    400
            );
        }

        /* Sort.Direction is an enum provided by Spring Data contains ASC and DESC */
        Sort.Direction direction;

        try {
            /* converting string sort revived from client into enum */
            direction = Sort.Direction.fromString(order);
        } catch (IllegalArgumentException exception) {
            throw new ApiException("Order must be ASC or DESC", 400);
        }

        /* creating a Sort object */
        Sort sorting = Sort.by(direction, property);

        /* If the admin is already sorting by user ID: */
        if (!"user.id".equals(property)) {
            sorting = sorting.and(Sort.by("user.id").ascending());
        }

        return PageRequest.of(pageNumber, pageSize, sorting);
    }

    private String fullName(User user) {
        return Stream.of(
                        user.getFirstName(),
                        user.getMiddleName(),
                        user.getLastName()
                )
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" "));
    }

    private String companyAddress(User user) {
        return user.getAddresses()
                .stream()
                .filter(address -> !address.isDeleted())
                .filter(address -> address.getLabel() == AddressType.OFFICE)
                .findFirst()
                .map(this::formatAddress)
                .orElse("");
    }

    private String formatAddress(Address address) {
        return Stream.of(
                        address.getAddressLine(),
                        address.getCity(),
                        address.getState(),
                        address.getCountry(),
                        address.getZipCode()
                )
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(", "));
    }

    @Override
    @Transactional
    public ApiResponseDTO activateUser(UUID userId) {
        return changeUserStatus(userId, true);
    }

    @Override
    @Transactional
    public ApiResponseDTO deactivateUser(UUID userId) {
        return changeUserStatus(userId, false);
    }

    private ApiResponseDTO changeUserStatus(UUID userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ApiException("Account not found", 404));

        if (user.isDeleted()) {
            throw new ApiException("Account not found", 404);
        }

        RoleEnums role = user.getRole().getAuthority();

        if (role == RoleEnums.ROLE_ADMIN) {
            throw new ApiException("Admin account status cannot be changed", 400);
        }

        if (user.isActive() == active) {
            throw new ApiException(
                    active ? "Account is already active" : "Account is already inactive",
                    400
            );
        }

        if (role == RoleEnums.ROLE_SELLER) {
            Seller seller = sellerRepository.findByUserId(userId)
                    .filter(profile -> !profile.isDeleted())
                    .orElseThrow(() ->
                            new ApiException("Seller profile not found", 404));

            seller.setApproved(active);
        } else {
            customerRepository.findByUserId(userId)
                    .filter(profile -> !profile.isDeleted())
                    .orElseThrow(() ->
                            new ApiException("Customer profile not found", 404));
        }

        user.setActive(active);

        if (active) {
            activationTokenRepository.deleteByUser(user);
            emailService.sendAccountActivationEmail(user.getEmail());
        } else {
            refreshTokenRepository.deleteByUser_Id(userId);
            accessTokenRepository.deleteByUser_Id(userId);

            emailService.sendAccountDeactivationEmail(user.getEmail());
        }

        return new ApiResponseDTO(
                active
                        ? "Account activated successfully"
                        : "Account deactivated successfully",
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO addMetadataField(String name) {

        String normalizedName = name.strip();

        if (metadataFieldRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ApiException("Metadata field name already exists", 409);
        }

        CategoryMetadataField field = new CategoryMetadataField();
        field.setName(normalizedName);

        metadataFieldRepository.save(field);

        return new ApiResponseDTO(
                "Metadata field created successfully",
                201
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MetadataFieldResponseDTO> getMetadataFields(
            int pageNumber,
            int pageSize,
            String name,
            String sort,
            String order
    ) {
        if (pageNumber < 0) {
            throw new ApiException("Page number must not be negative", 400);
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new ApiException("Page size must be between 1 and 100", 400);
        }

        if (!"id".equals(sort) && !"name".equals(sort)) {
            throw new ApiException("Sort field must be id or name", 400);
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

        PageRequest pageable = PageRequest.of(
                pageNumber,
                pageSize,
                sorting
        );

        String searchName = name == null ? "" : name.strip();

        return metadataFieldRepository
                .findByNameContainingIgnoreCase(searchName, pageable)
                .map(field -> new MetadataFieldResponseDTO(
                        field.getId(),
                        field.getName()
                ));
    }

    @Override
    @Transactional
    public CategoryResponseDTO addCategory(String name, UUID parentId) {

        String normalizedName = name.strip();

        if (categoryRepository.existsByNameIgnoreCaseAndIsDeletedFalse(normalizedName)) {
            throw new ApiException(messageService.get("category.name-exists"), 409);
        }

        Category parent = null;

        if (parentId != null) {
            parent = categoryRepository.findByIdAndIsDeletedFalse(parentId)
                    .orElseThrow(() ->
                            new ApiException(messageService.get("category.parent-not-found"), 404));

            if (!parent.getFieldValues().isEmpty()) {
                throw new ApiException(
                        messageService.get("category.parent-has-metadata"),
                        400
                );
            }

            if (productRepository
                    .existsByCategory_IdAndIsDeletedFalse(parentId)) {
                throw new ApiException(
                        messageService.get("category.parent-has-products"),
                        400
                );
            }
        }

        Category category = new Category();
        category.setName(normalizedName);
        category.setParentCategory(parent);

        Category savedCategory = categoryRepository.save(category);

        return new CategoryResponseDTO(
                savedCategory.getId(),
                savedCategory.getName(),
                parent == null ? null : parent.getId()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CategoryResponseDTO> getCategories(
            int pageNumber,
            int pageSize,
            String name,
            UUID parentId,
            String sort,
            String order
    ) {
        if (pageNumber < 0) {
            throw new ApiException("Page number must not be negative", 400);
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new ApiException("Page size must be between 1 and 100", 400);
        }

        if (!"id".equals(sort) && !"name".equals(sort)) {
            throw new ApiException("Sort field must be id or name", 400);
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

        PageRequest pageable = PageRequest.of(
                pageNumber,
                pageSize,
                sorting
        );

        String searchName = name == null ? "" : name.strip();

        Page<Category> categories;

        if (parentId == null) {
            categories = categoryRepository
                    .findByNameContainingIgnoreCaseAndIsDeletedFalse(searchName, pageable);
        } else {
            if (!categoryRepository.existsByIdAndIsDeletedFalse(parentId)) {
                throw new ApiException("Parent category not found", 404);
            }

            categories = categoryRepository
                    .findByParentCategory_IdAndNameContainingIgnoreCaseAndIsDeletedFalse(
                            parentId,
                            searchName,
                            pageable
                    );
        }

        return categories.map(category -> new CategoryResponseDTO(
                category.getId(),
                category.getName(),
                category.getParentCategory() == null
                        ? null
                        : category.getParentCategory().getId()
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryDetailsResponseDTO getCategory(UUID categoryId) {

        Category category = categoryRepository.findByIdAndIsDeletedFalse(categoryId)
                .orElseThrow(() ->
                        new ApiException("Category not found", 404));

        List<CategoryResponseDTO> parentChain = new ArrayList<>();

        Category parent = category.getParentCategory();

        while (parent != null) {
            parentChain.add(new CategoryResponseDTO(
                    parent.getId(),
                    parent.getName(),
                    parent.getParentCategory() == null
                            ? null
                            : parent.getParentCategory().getId()
            ));

            parent = parent.getParentCategory();
        }

        Collections.reverse(parentChain);

        List<CategoryResponseDTO> children = category.getSubCategories()
                .stream()
                .filter(child -> !child.isDeleted())
                .sorted(
                        Comparator.comparing(
                                Category::getName,
                                String.CASE_INSENSITIVE_ORDER
                        ).thenComparing(Category::getId)
                )
                .map(child -> new CategoryResponseDTO(
                        child.getId(),
                        child.getName(),
                        category.getId()
                ))
                .toList();

        List<CategoryMetadataValuesResponseDTO> metadataFields =
                getCategoryMetadataValues(categoryId);

        return new CategoryDetailsResponseDTO(
                category.getId(),
                category.getName(),
                parentChain,
                children,
                metadataFields
        );
    }

    @Override
    @Transactional
    public CategoryResponseDTO updateCategory(
            UUID categoryId,
            String name
    ) {
        Category category = categoryRepository.findByIdAndIsDeletedFalse(categoryId)
                .orElseThrow(() ->
                        new ApiException("Category not found", 404));

        String normalizedName = name.strip();

        boolean nameAlreadyExists = categoryRepository
                .existsByNameIgnoreCaseAndIdNotAndIsDeletedFalse(
                        normalizedName,
                        categoryId
                );

        if (nameAlreadyExists) {
            throw new ApiException("Category name already exists", 409);
        }

        category.setName(normalizedName);

        return new CategoryResponseDTO(
                category.getId(),
                category.getName(),
                category.getParentCategory() == null
                        ? null
                        : category.getParentCategory().getId()
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO addCategoryMetadataValues(
            UUID categoryId,
            UUID metadataFieldId,
            List<String> values
    ) {
        Category category = categoryRepository.findByIdAndIsDeletedFalse(categoryId)
                .orElseThrow(() ->
                        new ApiException("Category not found", 404));

        /* Does any category have this categoryId as its parent’s ID? */
        if (categoryRepository.existsByParentCategory_IdAndIsDeletedFalse(categoryId)) {
            throw new ApiException(
                    "Metadata values can only be assigned to leaf categories",
                    400
            );
        }

        CategoryMetadataField field = metadataFieldRepository
                .findById(metadataFieldId)
                .orElseThrow(() ->
                        new ApiException("Metadata field not found", 404));

        Set<String> requestValues = new HashSet<>();
        List<CategoryMetadataFieldValues> records = new ArrayList<>();

        for (String value : values) {
            String normalizedValue = value.strip();

            if (!requestValues.add(
                    normalizedValue.toLowerCase(Locale.ROOT)
            )) {
                throw new ApiException(
                        "Duplicate value in request: " + normalizedValue,
                        400
                );
            }

            boolean alreadyExists = metadataValuesRepository
                    .existsByCategory_IdAndMetadataField_IdAndValueIgnoreCase(
                            categoryId,
                            metadataFieldId,
                            normalizedValue
                    );

            if (alreadyExists) {
                throw new ApiException(
                        "Metadata value already exists: " + normalizedValue,
                        409
                );
            }

            CategoryMetadataFieldValues record =
                    new CategoryMetadataFieldValues();

            record.setCategory(category);
            record.setMetadataField(field);
            record.setValue(normalizedValue);

            records.add(record);
        }

        metadataValuesRepository.saveAll(records);

        return new ApiResponseDTO(
                "Category metadata values added successfully",
                201
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryMetadataValuesResponseDTO> getCategoryMetadataValues(
            UUID categoryId
    ) {
        if (!categoryRepository.existsByIdAndIsDeletedFalse(categoryId)) {
            throw new ApiException("Category not found", 404);
        }

        List<CategoryMetadataFieldValues> records = metadataValuesRepository
                .findAllByCategory_Id(
                        categoryId,
                        Sort.by("metadataField.name", "value", "id")
                );

        log.debug(
                "Loaded category metadata: categoryId={}, valueCount={}",
                categoryId,
                records.size()
        );

        Map<UUID, CategoryMetadataValuesResponseDTO> grouped =
                new LinkedHashMap<>();

        for (CategoryMetadataFieldValues record : records) {

            CategoryMetadataField field = record.getMetadataField();

            UUID fieldId = field.getId();

            if (!grouped.containsKey(fieldId)) {

                CategoryMetadataValuesResponseDTO newResponse =
                        new CategoryMetadataValuesResponseDTO(
                                fieldId,
                                field.getName(),
                                new ArrayList<>()
                        );

                grouped.put(fieldId, newResponse);
            }

            CategoryMetadataValuesResponseDTO response =
                    grouped.get(fieldId);

            response.getValues().add(record.getValue());
        }

        return new ArrayList<>(grouped.values());
    }

    @Override
    @Transactional
    public ApiResponseDTO deleteCategory(UUID categoryId) {

        Category category = categoryRepository
                .findByIdAndIsDeletedFalse(categoryId)
                .orElseThrow(() ->
                        new ApiException("Category not found", 404));

        if (categoryRepository
                .existsByParentCategory_IdAndIsDeletedFalse(categoryId)) {
            throw new ApiException(
                    "Cannot delete a category containing child categories",
                    400
            );
        }

        if (productRepository
                .existsByCategory_IdAndIsDeletedFalse(categoryId)) {
            throw new ApiException(
                    "Cannot delete a category containing undeleted products",
                    400
            );
        }

        category.setDeleted(true);

        return new ApiResponseDTO(
                "Category deleted successfully",
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO updateCategoryMetadataValues(
            UUID categoryId,
            UUID metadataFieldId,
            List<String> values
    ) {
        if (!categoryRepository.existsByIdAndIsDeletedFalse(categoryId)) {
            throw new ApiException("Category not found", 404);
        }

        if (!metadataFieldRepository.existsById(metadataFieldId)) {
            throw new ApiException("Metadata field not found", 404);
        }

        boolean associated = metadataValuesRepository
                .existsByCategory_IdAndMetadataField_Id(
                        categoryId,
                        metadataFieldId
                );

        if (!associated) {
            throw new ApiException(
                    "Metadata field is not associated with this category",
                    400
            );
        }

        addCategoryMetadataValues(
                categoryId,
                metadataFieldId,
                values
        );

        return new ApiResponseDTO(
                "Category metadata values updated successfully",
                200
        );
    }


}