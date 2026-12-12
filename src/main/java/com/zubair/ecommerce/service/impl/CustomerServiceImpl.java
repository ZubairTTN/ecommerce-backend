package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;

import java.util.List;

import com.zubair.ecommerce.entity.Address;
import com.zubair.ecommerce.entity.Category;
import com.zubair.ecommerce.repository.AddressRepository;
import com.zubair.ecommerce.entity.Customer;
import com.zubair.ecommerce.entity.User;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.CategoryRepository;
import com.zubair.ecommerce.repository.CustomerRepository;
import com.zubair.ecommerce.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final CategoryRepository categoryRepository;

    @Override
    @Transactional(readOnly = true)
    public CustomerResponseDTO getProfile(UUID userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Customer profile not found", 404));

        User user = customer.getUser();

        String fullName = Stream.of(
                        user.getFirstName(),
                        user.getMiddleName(),
                        user.getLastName()
                )
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(" "));

        return new CustomerResponseDTO(
                user.getId(),
                fullName,
                user.getEmail(),
                user.isActive(),
                customer.getContact()
        );
    }

    @Override
    @Transactional
    public CustomerResponseDTO updateProfile(
            UUID userId,
            UpdateCustomerProfileRequestDTO request
    ) {
        Customer customer = customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Customer profile not found", 404));

        User user = customer.getUser();

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName().strip());
        }

        if (request.getMiddleName() != null) {
            user.setMiddleName(request.getMiddleName().strip());
        }

        if (request.getLastName() != null) {
            user.setLastName(request.getLastName().strip());
        }

        if (request.getContact() != null) {
            customer.setContact(request.getContact());
        }

        return getProfile(userId);
    }

    @Override
    @Transactional
    public ApiResponseDTO addAddress(UUID userId, AddressDTO request) {

        Customer customer = customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Customer profile not found", 404));

        String addressLine = request.getAddressLine().strip();
        String city = request.getCity().strip();
        String state = request.getState().strip();
        String country = request.getCountry().strip();
        String zipCode = request.getZipCode().strip();

        Address existingAddress = addressRepository
                .findByUser_IdAndAddressLineAndCityAndStateAndCountryAndZipCode(
                        userId,
                        addressLine,
                        city,
                        state,
                        country,
                        zipCode
                )
                .orElse(null);

        if (existingAddress != null) {

            if (!existingAddress.isDeleted()) {
                throw new ApiException("Address already exists", 409);
            }

            existingAddress.setDeleted(false);
            existingAddress.setLabel(request.getLabel());

            return new ApiResponseDTO(
                    "Address restored successfully",
                    200
            );
        }

        Address address = new Address();

        address.setAddressLine(addressLine);
        address.setCity(city);
        address.setState(state);
        address.setCountry(country);
        address.setZipCode(zipCode);
        address.setLabel(request.getLabel());
        address.setUser(customer.getUser());

        addressRepository.save(address);

        return new ApiResponseDTO(
                "Address added successfully",
                201
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponseDTO> getAddresses(UUID userId) {

        customerRepository.findByUserId(userId)
                .filter(customer ->
                        !customer.isDeleted()
                                && !customer.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Customer profile not found", 404));

        return addressRepository
                .findAllByUser_IdAndIsDeletedFalse(userId)
                .stream()
                .map(address -> new AddressResponseDTO(
                        address.getId(),
                        address.getAddressLine(),
                        address.getCity(),
                        address.getState(),
                        address.getCountry(),
                        address.getZipCode(),
                        address.getLabel()
                ))
                .toList();
    }

    @Override
    @Transactional
    public ApiResponseDTO updateAddress(
            UUID userId,
            UUID addressId,
            AddressDTO request
    ) {
        customerRepository.findByUserId(userId)
                .filter(customer ->
                        !customer.isDeleted()
                                && !customer.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Customer profile not found", 404));

        Address address = addressRepository
                .findByIdAndUser_IdAndIsDeletedFalse(addressId, userId)
                .orElseThrow(() ->
                        new ApiException("Address not found", 404));

        address.setAddressLine(request.getAddressLine().strip());
        address.setCity(request.getCity().strip());
        address.setState(request.getState().strip());
        address.setCountry(request.getCountry().strip());
        address.setZipCode(request.getZipCode().strip());
        address.setLabel(request.getLabel());

        return new ApiResponseDTO(
                "Address updated successfully",
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO deleteAddress(UUID userId, UUID addressId) {

        customerRepository.findByUserId(userId)
                .filter(customer ->
                        !customer.isDeleted()
                                && !customer.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Customer profile not found", 404));

        Address address = addressRepository
                .findByIdAndUser_IdAndIsDeletedFalse(addressId, userId)
                .orElseThrow(() ->
                        new ApiException("Address not found", 404));

        address.setDeleted(true);

        return new ApiResponseDTO(
                "Address deleted successfully",
                200
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getCategories(UUID categoryId) {

        List<Category> categories;

        if (categoryId == null) {
            categories = categoryRepository
                    .findByParentCategoryIsNullAndIsDeletedFalseOrderByNameAscIdAsc();
        } else {
            if (!categoryRepository.existsByIdAndIsDeletedFalse(categoryId)) {
                throw new ApiException("Category not found", 404);
            }

            categories = categoryRepository
                    .findByParentCategory_IdAndIsDeletedFalseOrderByNameAscIdAsc(
                            categoryId
                    );
        }

        return categories.stream()
                .map(category -> new CategoryResponseDTO(
                        category.getId(),
                        category.getName(),
                        category.getParentCategory() == null
                                ? null
                                : category.getParentCategory().getId()
                ))
                .toList();
    }
}