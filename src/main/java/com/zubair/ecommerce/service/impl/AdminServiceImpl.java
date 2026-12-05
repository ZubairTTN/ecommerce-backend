package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.entity.*;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.*;
import com.zubair.ecommerce.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zubair.ecommerce.enums.RoleEnums;
import com.zubair.ecommerce.service.EmailService;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    /* this map defines the fields by which an admin is allowed to sort customers and sellers. */
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "user.id",
            "email", "user.email",
            "createdDate", "user.createdDate"
    );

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

        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ApiException("Category name already exists", 409);
        }

        Category parent = null;

        if (parentId != null) {
            parent = categoryRepository.findById(parentId)
                    .orElseThrow(() ->
                            new ApiException("Parent category not found", 404));

            if (productRepository
                    .existsByCategory_IdAndIsDeletedFalse(parentId)) {
                throw new ApiException(
                        "Cannot add a child to a category containing products",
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
                    .findByNameContainingIgnoreCase(searchName, pageable);
        } else {
            if (!categoryRepository.existsById(parentId)) {
                throw new ApiException("Parent category not found", 404);
            }

            categories = categoryRepository
                    .findByParentCategory_IdAndNameContainingIgnoreCase(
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

        Category category = categoryRepository.findById(categoryId)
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

        return new CategoryDetailsResponseDTO(
                category.getId(),
                category.getName(),
                parentChain,
                children
        );
    }


}