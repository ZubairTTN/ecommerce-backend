package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.CustomerResponseDTO;
import com.zubair.ecommerce.dto.SellerResponseDTO;
import com.zubair.ecommerce.entity.Address;
import com.zubair.ecommerce.entity.Customer;
import com.zubair.ecommerce.entity.User;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.CustomerRepository;
import com.zubair.ecommerce.repository.SellerRepository;
import com.zubair.ecommerce.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.entity.Seller;
import com.zubair.ecommerce.enums.RoleEnums;
import com.zubair.ecommerce.repository.AccessTokenRepository;
import com.zubair.ecommerce.repository.ActivationTokenRepository;
import com.zubair.ecommerce.repository.RefreshTokenRepository;
import com.zubair.ecommerce.repository.UserRepository;
import com.zubair.ecommerce.service.EmailService;

import java.util.UUID;
import java.util.Map;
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


}