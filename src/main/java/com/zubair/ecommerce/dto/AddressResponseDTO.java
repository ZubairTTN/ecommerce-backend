package com.zubair.ecommerce.dto;

import com.zubair.ecommerce.enums.AddressType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class AddressResponseDTO {

    private UUID id; // id will be used to select and update/delete the address
    private String addressLine;
    private String city;
    private String state;
    private String country;
    private String zipCode;
    private AddressType label;
}