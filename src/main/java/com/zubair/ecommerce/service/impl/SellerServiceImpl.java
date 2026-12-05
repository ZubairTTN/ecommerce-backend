package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.SellerResponseDTO;
import com.zubair.ecommerce.entity.Address;
import com.zubair.ecommerce.entity.Seller;
import com.zubair.ecommerce.entity.User;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.SellerRepository;
import com.zubair.ecommerce.service.SellerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zubair.ecommerce.dto.UpdateSellerProfileRequestDTO;
import com.zubair.ecommerce.dto.AddressDTO;
import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.repository.AddressRepository;

import java.util.List;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class SellerServiceImpl implements SellerService {

    private final SellerRepository sellerRepository;
    private final AddressRepository addressRepository;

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
            AddressDTO request
    ) {
        sellerRepository.findByUserId(userId)
                .filter(seller ->
                        !seller.isDeleted()
                                && !seller.getUser().isDeleted())
                .orElseThrow(() ->
                        new ApiException("Seller profile not found", 404));

        if (request.getLabel() != AddressType.OFFICE) {
            throw new ApiException(
                    "Seller company address must have the OFFICE label",
                    400
            );
        }

        List<Address> officeAddresses = addressRepository
                .findAllByUser_IdAndIsDeletedFalse(userId)
                .stream()
                .filter(address -> address.getLabel() == AddressType.OFFICE)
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

        address.setAddressLine(request.getAddressLine().strip());
        address.setCity(request.getCity().strip());
        address.setState(request.getState().strip());
        address.setCountry(request.getCountry().strip());
        address.setZipCode(request.getZipCode().strip());

        return new ApiResponseDTO(
                "Office address updated successfully",
                200
        );
    }
}