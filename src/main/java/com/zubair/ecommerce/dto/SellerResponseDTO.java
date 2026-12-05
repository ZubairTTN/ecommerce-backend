package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class SellerResponseDTO {

    private UUID id;
    private String fullName;
    private String email;
    private boolean active;
    private String companyName;
    private String companyContact;
    private String companyAddress;
}