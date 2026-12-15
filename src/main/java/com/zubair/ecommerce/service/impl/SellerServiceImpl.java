package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.entity.*;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.CategoryMetadataFieldValuesRepository;
import com.zubair.ecommerce.repository.CategoryRepository;
import com.zubair.ecommerce.repository.SellerRepository;
import com.zubair.ecommerce.service.SellerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zubair.ecommerce.repository.AddressRepository;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class SellerServiceImpl implements SellerService {

    private final SellerRepository sellerRepository;
    private final AddressRepository addressRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryMetadataFieldValuesRepository metadataValuesRepository;

    @Override
    @Transactional(readOnly = true)
    public SellerResponseDTO getProfile(UUID userId) {

        Seller seller = sellerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Seller profile not found", 404));

        User user = seller.getUser();

        String fullName = Stream.of(
                        user.getFirstName(),
                        user.getMiddleName(),
                        user.getLastName()
                )
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" "));

        String companyAddress = user.getAddresses()
                .stream()
                .filter(address ->
                        !address.isDeleted()
                                && address.getLabel() == AddressType.OFFICE)
                .findFirst()
                .map(this::formatAddress)
                .orElse("");

        return new SellerResponseDTO(
                user.getId(),
                fullName,
                user.getEmail(),
                user.isActive(),
                seller.getCompanyName(),
                seller.getCompanyContact(),
                companyAddress
        );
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
    public SellerResponseDTO updateProfile(
            UUID userId,
            UpdateSellerProfileRequestDTO request
    ) {
        Seller seller = sellerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Seller profile not found", 404));

        User user = seller.getUser();

        if (request.getCompanyName() != null) {
            String companyName = request.getCompanyName().strip();

            boolean alreadyExists = sellerRepository
                    .existsByCompanyNameIgnoreCaseAndIdNot(
                            companyName,
                            seller.getId()
                    );

            if (alreadyExists) {
                throw new ApiException("Company name already exists", 409);
            }

            seller.setCompanyName(companyName);
        }

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName().strip());
        }

        if (request.getMiddleName() != null) {
            user.setMiddleName(request.getMiddleName().strip());
        }

        if (request.getLastName() != null) {
            user.setLastName(request.getLastName().strip());
        }

        if (request.getCompanyContact() != null) {
            seller.setCompanyContact(request.getCompanyContact());
        }

        return getProfile(userId);
    }

    @Override
    @Transactional
    public ApiResponseDTO updateAddress(
            UUID userId,
            UpdateSellerAddressRequestDTO request
    ) {
        sellerRepository.findByUserId(userId)
                .filter(seller ->
                        !seller.isDeleted()
                                && !seller.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Seller profile not found", 404));

        boolean emptyRequest =
                request.getAddressLine() == null
                        && request.getCity() == null
                        && request.getState() == null
                        && request.getCountry() == null
                        && request.getZipCode() == null;

        if (emptyRequest) {
            throw new ApiException(
                    "Provide at least one address field to update",
                    400
            );
        }

        List<Address> officeAddresses = addressRepository
                .findAllByUser_IdAndIsDeletedFalse(userId)
                .stream()
                .filter(address ->
                        address.getLabel() == AddressType.OFFICE)
                .toList();

        if (officeAddresses.isEmpty()) {
            throw new ApiException("Office address not found", 404);
        }

        if (officeAddresses.size() > 1) {
            throw new ApiException(
                    "Multiple office addresses found; cannot select one to update",
                    409
            );
        }

        Address address = officeAddresses.getFirst();

        if (request.getAddressLine() != null) {
            address.setAddressLine(request.getAddressLine().strip());
        }

        if (request.getCity() != null) {
            address.setCity(request.getCity().strip());
        }

        if (request.getState() != null) {
            address.setState(request.getState().strip());
        }

        if (request.getCountry() != null) {
            address.setCountry(request.getCountry().strip());
        }

        if (request.getZipCode() != null) {
            address.setZipCode(request.getZipCode().strip());
        }

        return new ApiResponseDTO(
                "Office address updated successfully",
                200
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDetailsResponseDTO> getCategories() {

        List<Category> categories =
                categoryRepository.findUndeletedLeafCategories();

        List<CategoryDetailsResponseDTO> response = new ArrayList<>();

        for (Category category : categories) {

            response.add(toSellerCategoryDetails(category));
        }

        return response;
    }

    private CategoryDetailsResponseDTO toSellerCategoryDetails(
            Category category
    ) {

        return new CategoryDetailsResponseDTO(
                category.getId(),
                category.getName(),
                getParentChain(category),
                List.of(),
                getMetadataValues(category.getId())
        );
    }


    private List<CategoryResponseDTO> getParentChain(Category category) {

        List<CategoryResponseDTO> parentChain = new ArrayList<>();

        Category parent = category.getParentCategory();

        while (parent != null) {

            UUID parentId = null;

            if (parent.getParentCategory() != null) {
                parentId = parent.getParentCategory().getId();
            }

            CategoryResponseDTO parentDTO = new CategoryResponseDTO(
                    parent.getId(),
                    parent.getName(),
                    parentId
            );

            parentChain.add(parentDTO);

            parent = parent.getParentCategory();
        }

        Collections.reverse(parentChain);

        return parentChain;
    }


    private List<CategoryMetadataValuesResponseDTO> getMetadataValues(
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

            UUID fieldId = field.getId();

            if (!grouped.containsKey(fieldId)) {

                CategoryMetadataValuesResponseDTO metadataDTO =
                        new CategoryMetadataValuesResponseDTO(
                                fieldId,
                                field.getName(),
                                new ArrayList<>()
                        );

                grouped.put(fieldId, metadataDTO);
            }

            CategoryMetadataValuesResponseDTO metadataDTO =
                    grouped.get(fieldId);

            metadataDTO.getValues().add(record.getValue());
        }

        return new ArrayList<>(grouped.values());
    }
}