package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, UUID> {
    List<Address> findAllByUser_IdAndIsDeletedFalse(UUID userId);
    Optional<Address> findByIdAndUser_IdAndIsDeletedFalse(
            UUID addressId,
            UUID userId
    );

    Optional<Address>
    findByUser_IdAndAddressLineAndCityAndStateAndCountryAndZipCode(
            UUID userId,
            String addressLine,
            String city,
            String state,
            String country,
            String zipCode
    );
}
